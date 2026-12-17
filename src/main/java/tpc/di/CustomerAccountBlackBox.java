/*******************************************************************************
 * Copyright (c) 2013, bankmark and/or its affiliates. All rights reserved. 
 * bankmark UG PROPRIETARY/CONFIDENTIAL. Use is subject to license terms.
 *
 *
 ******************************************************************************/
package tpc.di;

import java.util.concurrent.BlockingQueue;

import pdgf.Controller;
import pdgf.common.NumberUtils;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.CDCUpdateProducer;
import pdgf.core.dataGenerator.UpdateBlackBox;
import pdgf.core.dataGenerator.beans.Update;
import pdgf.core.dataGenerator.beans.WorkUnit;
import pdgf.core.dbSchema.Field;
import pdgf.core.dbSchema.Project;
import pdgf.core.dbSchema.Table;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.util.Constants;
import pdgf.util.math.BijectivePermutation;
import pdgf.util.math.GrowingOffsetPermutation;
import tpc.di.scheduler.CustomerMgmtScheduler.TableFieldUpdateTripple;

/**
 * Encapsulates Customer<-> Account reference relationship over time
 * 
 * @author Michael Frank
 * @version 1.0 Aug 20 2011
 * 
 */
public class CustomerAccountBlackBox extends UpdateBlackBox {

	public enum CaACTION {
		// new customer + 1 new account
		NEW(TPC_DI_CONSTANTS.TABLE_CUSTOMERMGMT_NEW_ENTRY),

		// update customer
		UPDCUST(TPC_DI_CONSTANTS.TABLE_CUSTOMERMGMT_UPDCUST_ENTRY),

		// inactive customer ("DELETE" action)
		INACT(TPC_DI_CONSTANTS.TABLE_CUSTOMERMGMT_INACT_ENTRY),
		// new account
		ADDACCT(TPC_DI_CONSTANTS.TABLE_CUSTOMERMGMT_ADDACCT_ENTRY),

		// update account
		UPDACCT(TPC_DI_CONSTANTS.TABLE_CUSTOMERMGMT_UPDACCT_ENTRY),

		// close account
		CLOSEACCT(TPC_DI_CONSTANTS.TABLE_CUSTOMERMGMT_CLOSEACCT_ENTRY),

		HISTORICAL(null), NOT_AFFECTED(null), IN_FUTURE(null);
		public String columnLayout;
		public TableFieldUpdateTripple[] tableFieldUpdateTripple;

		CaACTION(String columnLayout) {
			this.tableFieldUpdateTripple = null;
			this.columnLayout = columnLayout;
		}

		public TableFieldUpdateTripple[] getTableFieldUpdateTripple() {
			return tableFieldUpdateTripple;
		}

	}

	enum ParentTables {
		CUSTOMER(TPC_DI_CONSTANTS.TABLE_CUSTOMER), ACCOUNT(
				TPC_DI_CONSTANTS.TABLE_ACCOUNT), CUSTOMERMGMT(
				TPC_DI_CONSTANTS.TABLE_CUSTOMERMGMT);

		private String tableName;

		ParentTables(String tableName) {
			this.tableName = tableName;
		}

		public String getTableName() {
			return tableName;

		}

		@Override
		public String toString() {
			return tableName;
		}

		public static String getSupportedParrents() {
			StringBuilder sb = new StringBuilder();
			for (ParentTables p : ParentTables.values()) {
				sb.append(p.getTableName());
				sb.append(' ');
			}
			return sb.toString();
		}

		public static ParentTables getParent(Table t) {
			for (ParentTables p : ParentTables.values()) {
				if (p.getTableName().equals(t.getName())) {
					return p;
				}
			}
			return null;
		}
	}

	// Account metadata
	private Table accountTable;
	private UpdateBlackBox accountBB;
	// private GrowingOffsetPermutation accountBiPerm;
	private long histAccIds;
	private long newAccIDsPerUpdate;
	private long delAccIdsPerUpdate;
	private long changeAccIDsPerUpdate;

	// Customer metadata
	private Table customerTable;
	private UpdateBlackBox customerBB;
	private GrowingOffsetPermutation cutomerBiPerm;
	private long newUserIDsPerUpdate;
	private long delUserIDsPerUpdate;
	private long changeUserIDsPerUpdate;

	private int maxUpdates;
	private BijectivePermutation[] helperPermutations;
	private ParentTables parent;

	public CustomerAccountBlackBox() throws ConfigurationException {
		super();
	}

	@Override
	public boolean initialize(Table parentTable) throws ConfigurationException,
			XmlException {

		// FIXME PERFORMANCE in massive parallel environment! make initialize
		// aware of p.isClone() and copy references to non conflicting resources

		super.initialize(parentTable);
		Project p = parentTable.getProject();

		if ((parent = ParentTables.getParent(parentTable)) == null) {
			throw new ConfigurationException(parentTable.getNodeInfo() + "<"
					+ Table.NODE_PARSER_updateBB
					+ "> can only be child of one of these tables: "
					+ ParentTables.getSupportedParrents());
		}

		// System.out.println("initializing CustomerAccountBlackBox of table: '"
		// + parent.getTableName() + "' ........");
		// account stuff
		this.accountTable = p.getTable(ParentTables.ACCOUNT.getTableName());
		this.accountBB = accountTable.getUpdateBlackBox();

		this.customerTable = p.getTable(ParentTables.CUSTOMER.getTableName());
		this.customerBB = customerTable.getUpdateBlackBox();

		if (accountTable != parentTable && !accountBB.isInitialized()) {
			getProject().initializeMeLater(this,
					"AccountBlackBox not ready: " + accountBB.getNodeInfo());
			return false; // initialize fail

		}
		if (customerTable != parentTable && !customerBB.isInitialized()) {
			getProject().initializeMeLater(this,
					"CustomerBlackBox not ready: " + customerBB.getNodeInfo());
			return false; // initialize fail
		}

		// accountBiPerm = accountBB.getInternalPermutation();
		histAccIds = accountBB.getNewIDsCountInUpdate(0);
		newAccIDsPerUpdate = accountBB.getNewIDsCountInUpdate(1);
		delAccIdsPerUpdate = accountBB.getDeletedIDsCountInUpdate(1);
		changeAccIDsPerUpdate = accountBB.getChangedIDsCountInUpdate(1);

		// Customer stuff

		cutomerBiPerm = customerBB.getInternalPermutation();
		newUserIDsPerUpdate = customerBB.getNewIDsCountInUpdate(1);
		delUserIDsPerUpdate = customerBB.getDeletedIDsCountInUpdate(1);
		changeUserIDsPerUpdate = customerBB.getChangedIDsCountInUpdate(1);

		maxUpdates = Math.max(customerTable.getUpdateLastID(),
				accountTable.getUpdateLastID());

		AbstractPDGFRandom r = p.getNewElementRng(p.getSeedingStrategy()
				.getProjectSeed());
		r.setSeed(r.nextLong());

		if (p.getProject().isClone()) {
			Table rootsTable = p.getCloneSource().getTable(
					parentTable.getTableID());
			helperPermutations = ((CustomerAccountBlackBox) rootsTable
					.getUpdateBlackBox()).helperPermutations;
		} else {

			// historical size is a special case. Since no customers can deleted
			// in
			// this update, we can pick a random one to add a customer account
			// to.
			helperPermutations = new BijectivePermutation[maxUpdates + 1];

			helperPermutations[0] = BijectivePermutation.newInstance(
					customerBB.getNewIDsCountInUpdate(0), r);

			long max;
			for (int i = 1; i < helperPermutations.length; i++) {
				// historical size + all newUsers till last update - deleted
				// users
				// till this update
				max = customerBB.getNewIDsCountInUpdate(0)
						+ newUserIDsPerUpdate * (i - 1) - delUserIDsPerUpdate
						* i;
				helperPermutations[i] = BijectivePermutation
						.newInstance(max, r);
				// System.out.println("valid user ids in update " + i + " : " +
				// (max+1) + " maxUserID till update: " +
				// customerBB.getMaxID(i-1)
				// +" deltedIdsPerUpdate: " + delUserIDsPerUpdate);
			}
		}
		return false; // initialize success
		// test();
	}

	@Override
	public Update getNewUpdateObject(ACTION action, int updateID,
			long inUpdateRowID, long rowsInUpdate, long rowsTillLastUpdate,
			int tableID, long idx) {
		return new CustomerAccountUpdate(action, updateID, inUpdateRowID,
				rowsInUpdate, rowsTillLastUpdate, tableID, this, idx);
	}

	@Override
	public Update getNewUpdateObject(long id, ACTION action, int updateID,
			long inUpdateRowID, long rowsInUpdate, long rowsTillLastUpdate,
			int tableID) {
		if (Constants.VALIDATE_MODE) {
			if (action == ACTION.ACTION_NEW
					&& updateID != getNewInWhichUpdateID(id)) {

				throw new IllegalArgumentException(
						"VALIDATION_MODE FATAL ERROR  while creating new UpdateObject!\n"
								+ "provided id:"
								+ id
								+ " is defined as 'NEW' in update="
								+ updateID
								+ " but it is not. getNewInWhichUpdateID("
								+ id
								+ ") retured: "
								+ getNewInWhichUpdateID(id)
								+ ".\nFailed check: updateID="
								+ updateID
								+ " != "
								+ getNewInWhichUpdateID(id)
								+ "=ubb.getNewInWhichUpdateID(id)\nNewIDsThisUpdate: "
								+ getNewIDsCountInUpdate(updateID)

								+ "\ngetMaxID("
								+ (updateID - 1)
								+ ")"
								+ getMaxID(updateID - 1)

								+ "\ngetMaxID("
								+ updateID
								+ ")"
								+ getMaxID(updateID)

								+ "\ngetMaxID("
								+ (updateID + 1)
								+ ")"
								+ getMaxID(updateID + 1)
								+ "\n"
								+ this.toString());

			}
		}
		return new CustomerAccountUpdate(id, action, updateID, inUpdateRowID,
				rowsInUpdate, rowsTillLastUpdate, tableID, this);

	}

	// @Override
	// protected Update getNewUpdateObject(long id, ACTION action, int updateID,
	// int tableID, long maxIDLastUpdate, long rowsTillLastUpdate, long
	// inUpdateRowID, long rowsThisUpdate,
	// int[] fieldUpdateIDs) {
	// return new CustomerAccountUpdate(id, action, updateID, tableID,
	// maxIDLastUpdate, rowsTillLastUpdate,inUpdateRowID , rowsThisUpdate,
	// fieldUpdateIDs);
	// }
	//
	//
	// @Override
	// protected Update getNewUpdateObject(long id, ACTION action, int updateID,
	// int tableID, long maxIDLastUpdate, long maxRowIDLastUpdate,
	// long currentRow, long rowsInUpdate) {
	// return new CustomerAccountUpdate (id, action, updateID,
	// tableID, maxIDLastUpdate, maxRowIDLastUpdate,
	// currentRow, rowsInUpdate);
	// }

	@Override
	public CDCUpdateProducer newCDCUpdateProducerInstance(int updateID,
			BlockingQueue<WorkUnit> updatesQueue, int workUnitSize,
			int workerCount) {

		return new CustomerAccountUpdateProducer(this, updateID, updatesQueue,
				workUnitSize, workerCount);
	}

	@Override
	public Update getUpdate(long id, int updateID) {
		return getCustomerAccountUpdate((CustomerAccountUpdate) super
				.getUpdate(id, updateID));
	}

	public long getCustomerIDForAccountID(long accID) {
		int updateID;
		if (accID < histAccIds) {
			updateID = 0;
		} else {
			updateID = (int) ((accID - histAccIds) / newAccIDsPerUpdate + 1);
		}
		return getCustomerIDForAccountID(accID, updateID);
	}

	public boolean isFirstAccountOfCustomer(long accID, int updateID) {
		long accountUpdateOffset = accountBB.getMaxID(updateID - 1);

		accID = accID - accountUpdateOffset;
		return accID < newUserIDsPerUpdate;
	}

	public long getCustomerIDForAccountID(long accID, int updateID) {
		long selected_C_ID;
		// special case: historical data
		if (updateID <= 0) {
			long customerUpdateOffset = customerBB.getMaxID(0);
			// as long as we have enough new customers in the same update we use
			// them in order of appearance. Else we select a random existing id
			if (accID <= customerUpdateOffset) {
				selected_C_ID = accID;
			} else {
				long perm = helperPermutations[updateID].getPermutation(accID
						- customerUpdateOffset);
				selected_C_ID = cutomerBiPerm.getPermutation(perm, 0);
			}
			// System.out.println("map acc:" + accID + "->" + selected_C_ID);
		} else {

			// idx [0, accBB.getNewIDCount(updateID) [
			long idx = accID - accountBB.getMaxID(updateID - 1) - 1;
			if (Constants.VALIDATE_MODE) {
				if (idx < 0 || idx >= getNewIDsCountInUpdate(updateID)) {

					throw new IllegalArgumentException(
							"VALIDATION_MODE FATAL ERROR index calcuation of "
									+ this.getClass().getSimpleName()
									+ ".getCustomerIDForAccountID() is out of bound: [0, "
									+ getNewIDsCountInUpdate(updateID)
									+ "[. idx=" + idx + " a_ID: " + accID);
				}
			}
			/*
			 * we have two cases. First we have to make sure that each new
			 * Customer gets an account. Second: for the accounts left we can
			 * pick an existing customer from updateID
			 */

			// get a new Customer
			if (idx < newUserIDsPerUpdate) {
				selected_C_ID = customerBB.getMaxID(updateID - 1) + idx + 1;
				if (Constants.VALIDATE_MODE) {
					if (selected_C_ID <= customerBB.getMaxID(updateID - 1)
							|| selected_C_ID > customerBB.getMaxID(updateID)) {
						throw new IllegalArgumentException(
								"VALIDATION_MODE FATAL ERROR c_id calculation form index of "
										+ this.getClass().getSimpleName()
										+ ".getCustomerIDForAccountID() is out of bound: ["
										+ (customerBB.getMaxID(updateID - 1) + 1)
										+ ", " + customerBB.getMaxID(updateID)
										+ "]. c_id=" + selected_C_ID + " idx="
										+ idx + " a_id: " + accID);

					}
				}
				// get a existing customer
			} else {
				idx = idx - newUserIDsPerUpdate;
				long perm = helperPermutations[updateID].getPermutation(idx);

				// choose an existing customer but skip the part of deleted
				// customers
				selected_C_ID = cutomerBiPerm.getPermutation(perm
						+ delUserIDsPerUpdate, updateID - 1);
			}
		}
		return selected_C_ID;
	}

	private CustomerAccountUpdate getCustomerAccountUpdate(
			CustomerAccountUpdate caUp) {

		initCAUpdated(caUp);
		return caUp;
	}

	private void initCAUpdated(CustomerAccountUpdate caUp) {
		switch (parent) {
		case CUSTOMER:
			switch (caUp.getOriginalAction()) {
			case ACTION_NEW:
				caUp.setCustomerAccountAction(CaACTION.NEW);
				break;
			case ACTION_CHANGE:
				caUp.setCustomerAccountAction(CaACTION.UPDCUST);
				break;
			case ACTION_DELETE:
				caUp.setCustomerAccountAction(CaACTION.INACT);
				break;
			case IN_FUTURE:
				caUp.setCustomerAccountAction(CaACTION.IN_FUTURE);
				break;
			case NOT_AFFECTED:
				caUp.setCustomerAccountAction(CaACTION.NOT_AFFECTED);
				break;
			default:
				throw new RuntimeException(
						"Developer exception! Unhandled update ACTION enum switch case: '"
								+ caUp.getAction().name()
								+ "'. check UpdateBlackBox.ACTION enum for new values.");
			}

			break;
		case ACCOUNT:
			final long accID = caUp.getId();
			caUp.accountID = accID;
			caUp.customerID = getCustomerIDForAccountID(accID);

			switch (caUp.getOriginalAction()) {
			case ACTION_NEW:
				caUp.setCustomerAccountAction(CaACTION.ADDACCT);
				break;
			case ACTION_CHANGE:
				caUp.setCustomerAccountAction(CaACTION.UPDACCT);
				break;
			case ACTION_DELETE:
				caUp.setCustomerAccountAction(CaACTION.CLOSEACCT);
				break;
			case IN_FUTURE:
				caUp.setCustomerAccountAction(CaACTION.IN_FUTURE);
				break;
			case NOT_AFFECTED:
				caUp.setCustomerAccountAction(CaACTION.NOT_AFFECTED);
				break;
			default:
				throw new RuntimeException(
						"Developer exception! Unhandled update ACTION enum switch case: '"
								+ caUp.getAction().name()
								+ "'. check UpdateBlackBox.ACTION enum for new values.");
			}

			break;
		case CUSTOMERMGMT:

			break;
		default:
			throw new RuntimeException(
					"Developer exception. Unhandled switch case, probably due to new entry in Enum: ParentTables");

		}
	}

	private void test() {

		System.out.println("newAccPerUpdate:\t" + newAccIDsPerUpdate
				+ "\ndelAccPerUpdate:\t" + delAccIdsPerUpdate
				+ "\nchangeAccPerUpdate:\t" + changeAccIDsPerUpdate
				+ "\nnewUserIDsPerUpdate:\t" + newUserIDsPerUpdate
				+ "\ndelUserIDsPerUpdate:\t" + delUserIDsPerUpdate
				+ "\nchangeUserIDsPerUpdate:\t" + changeUserIDsPerUpdate
				+ "\nmaxUpdates:\t\t" + maxUpdates);

		Table cust = Controller.getInstance().getProject().getTable("Customer");
		Field[] cFields = cust.getFields();
		Table acc = Controller.getInstance().getProject().getTable("Account");
		Field[] aFields = acc.getFields();

		Table custMgmt = Controller.getInstance().getProject()
				.getTable("CustomerMgmt");
		Field[] cmFields = custMgmt.getFields();
		for (int i = 0; i < cFields.length; i++) {
			System.out.print(cust.getName() + ":" + cFields[i].getName() + ",");

		}
		System.out.println("\nAccount:");
		for (int i = 0; i < aFields.length; i++) {
			System.out.print(acc.getName() + ":" + aFields[i].getName() + ",");

		}
		System.out.println("\ncustMgmt:");
		for (int i = 0; i < cmFields.length; i++) {
			System.out.print(custMgmt.getName() + ":" + cmFields[i].getName()
					+ ",");

		}

		// String format = "%s%-10s | %-10s %-10s\n";
		// for (int i = 0; i <= maxUpdates; i++) {
		// System.out.println("\nupdateID = " + i);
		// long[] cNewIDs = customerBB.getNewIDs(i);
		// long[] cDelIDs = customerBB.getDeletedIDs(i);
		// long[] cChangeIDs = customerBB.getChangedIDs(i);
		// long[] aNewIDs = accountBB.getNewIDs(i);
		// long[] aDelIDs = accountBB.getDeletedIDs(i);
		// long[] aChangeIDs = accountBB.getChangedIDs(i);
		// System.out.printf(format, "  ", "CustomerTab", "AccountTab", "");
		// System.out.printf(format, "  ", "c_id", "a_id", "c_id ");
		// printTwoArrays(format, "n ", cNewIDs, aNewIDs);
		// printTwoArrays(format, "d ", cDelIDs, aDelIDs);
		// printTwoArrays(format, "c ", cChangeIDs, aChangeIDs);
		//
		// }

		// System.exit(0);

	}

	private void printTwoArrays(String format, String pre, long[] cutomer,
			long[] account) {
		int max = Math.max(cutomer.length, account.length);
		for (int j = 0; j < max; j++) {
			String cID = "", aID = "", cIdForAId = "";
			if (cutomer.length > j) {
				cID = String.valueOf(cutomer[j]);
			}
			if (account.length > j) {
				aID = String.valueOf(account[j]);
				cIdForAId = String
						.valueOf(getCustomerIDForAccountID(account[j]));
			}

			System.out.printf(format, pre, cID, aID, cIdForAId);
		}
	}

	public class CustomerAccountUpdateProducer extends CDCUpdateProducer {

		public CustomerAccountUpdateProducer(UpdateBlackBox ubb, int updateID,
				BlockingQueue<WorkUnit> q, int workUnitSize, int workerCount) {
			super(ubb, updateID, q, workUnitSize, workerCount);
		}

		@Override
		public RowIDProvider getRowIdMappigProvider() {
			return null;
		}

		@Override
		protected void enqueueUpdate(Update u) {
			// System.out.println("CustAccBB: id: " + u.getId() + " action: "
			// +u.getAction() +" " );
			super.enqueueUpdate(getCustomerAccountUpdate((CustomerAccountUpdate) u));
		}

	}

	public class CustomerAccountUpdate extends Update {
		private long accountID = NumberUtils.INT_NOT_SET;
		private long customerID = NumberUtils.INT_NOT_SET;
		private CustomerAccountBlackBox.CaACTION caAction;

		public CustomerAccountUpdate(Update u) {
			super(u);

		}

		private CustomerAccountUpdate(ACTION action, int updateID,
				long inUpdateRowID, long rowsThisUpdate,
				long rowsTillLastUpdate, int tableID,
				UpdateBlackBox updateBlackBox, long idx) {
			super(action, updateID, inUpdateRowID, rowsThisUpdate,
					rowsTillLastUpdate, tableID, updateBlackBox, idx);
		}

		private CustomerAccountUpdate(long id, ACTION action, int updateID,
				long inUpdateRowID, long rowsThisUpdate,
				long rowsTillLastUpdate, int tableID,
				UpdateBlackBox updateBlackBox) {
			super(id, action, updateID, inUpdateRowID, rowsThisUpdate,
					rowsTillLastUpdate, tableID, updateBlackBox);
		}

		@Override
		public UpdateBlackBox.ACTION getAction() {

			// throw new RuntimeException(
			//
			// "Access to this field is not permitted. Cast this Update to CustomerAccountUpdate and use getCustomerAccountAction() instead. This error will remain until extendable enums are available");
			return getOriginalAction();
		}

		public ACTION getOriginalAction() {
			return super.getAction();
		}

		public void setAccountID(long accountID) {
			this.accountID = accountID;
		}

		public long getAccountID() {
			return accountID;
		}

		public void setCustomerID(long customerID) {
			this.customerID = customerID;
		}

		public long getCustomerID() {
			return customerID;
		}

		public void setCustomerAccountAction(
				CustomerAccountBlackBox.CaACTION action) {
			this.caAction = action;
		}

		public CustomerAccountBlackBox.CaACTION getCustomerAccountAction() {
			return caAction;
		}

		@Override
		public void initialize(UpdateBlackBox ubb) {

			if (initializer == null) {
				runDefaultInitializer(ubb);
			} else {
				initializer.initialize(this, ubb);
			}
			if (ubb instanceof CustomerAccountBlackBox) {
				CustomerAccountBlackBox cabb = (CustomerAccountBlackBox) ubb;
				cabb.initCAUpdated(this);
				// System.out.println("init update " + this);
				// skip tests of superclass
			}
		}

		@Override
		public String toString() {
			return super.toString() + "CAAction:" + caAction + " c_ID:"
					+ customerID + " a_id:" + accountID + "}";
		}
	}

	// public long[] getAccountIDsForCustomerID(long custID, int updateID) {
	// long [] accunts = new long[updateID+1];
	// int pos =0;
	// for (int i = 0; i <= updateID; i++) {
	// InverseElement inv = cutomerBiPerm.getInversePermutation(custID, i);
	// if(inv.generation==i){
	// long accountUpdateOffset = accountBB.getMaxID(i);
	// long customerUpdateOffset = customerBB.getMaxID(i);
	// long x = inv.element-customerUpdateOffset;
	//
	// }
	// }
	// }
}
