/*******************************************************************************
 * Copyright (c) 2013, bankmark and/or its affiliates. All rights reserved. 
 * bankmark UG PROPRIETARY/CONFIDENTIAL. Use is subject to license terms.
 *
 *
 ******************************************************************************/

package tpc.di;

import java.util.Arrays;

import org.apache.log4j.Logger;

import pdgf.common.NumberUtils;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.UpdateBlackBox;
import pdgf.core.dataGenerator.beans.Update;
import pdgf.core.dbSchema.Project;
import pdgf.core.dbSchema.Table;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.util.Constants;
import pdgf.util.math.GrowingCrossProduct;
import pdgf.util.math.GrowingCrossProduct.Pair;
import pdgf.util.math.GrowingOffsetPermutation;

/**
 * @author Michael Frank
 * @version 1.0 March 09 2012
 * 
 */
public class WatchHistoryBlackBox extends UpdateBlackBox {

	private static final Logger log = Logger
			.getLogger(WatchHistoryBlackBox.class);

	public WatchHistoryBlackBox() throws ConfigurationException {
		super();
	}

	enum ParentTables {
		CUSTOMER(TPC_DI_CONSTANTS.TABLE_CUSTOMER), FINWIRE_sec(
				TPC_DI_CONSTANTS.TABLE_FINWIRE_sec), WATCHHISTORY(
				TPC_DI_CONSTANTS.TABLE_WatchHistory);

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

	private ParentTables parent;
	private int maxUpdates;
	private GrowingCrossProduct custSecurityCrossProduct;
	private GrowingOffsetPermutation deletedCrossProducts;

	// Finwire Security metadata
	private Table finwire_sec_Table;
	private UpdateBlackBox finwire_secBB;
	private long histFinwire_secIds;
	private long newFinwire_secIDsPerUpdate;
	private long delFinwire_secIdsPerUpdate;
	private long changeFinwire_secIDsPerUpdate;

	// Customer metadata
	private Table customerTable;
	private UpdateBlackBox customerBB;
	private GrowingOffsetPermutation cutomerBiPerm;
	private long histUsersIDs;
	private long newUserIDsPerUpdate;
	private long delUserIDsPerUpdate;
	private long changeUserIDsPerUpdate;
	private long[] deletedHelperPerm_offsets;
	private int updateIDOffset;
	private long[] deletedHelperPerm_sizes;

	@Override
	public boolean initialize(Table t) throws ConfigurationException,
			XmlException {
		super.initialize(t);

		// #################################
		// init1: check existence of required resources
		// #################################
		Project p = t.getProject();
		log.debug("initializing WatchHistoryBlackBox of table: '" + t.getName()
				+ "'...");

		if ((parent = ParentTables.getParent(t)) == null) {
			throw new ConfigurationException(getNodeInfo()
					+ " can only be child of one of these tables: "
					+ ParentTables.getSupportedParrents());
		}

		this.finwire_sec_Table = p.getTable(ParentTables.FINWIRE_sec
				.getTableName());
		this.customerTable = p.getTable(ParentTables.CUSTOMER.getTableName());
		if (finwire_sec_Table == null) {
			throw new ConfigurationException(getNodeInfo()
					+ " requires the existance of an table called: '"
					+ ParentTables.FINWIRE_sec.getTableName());
		}

		if (customerTable == null) {
			throw new ConfigurationException(getNodeInfo()
					+ " requires the existance of an table called: '"
					+ ParentTables.CUSTOMER.getTableName());
		}

		this.finwire_secBB = finwire_sec_Table.getUpdateBlackBox();
		if (finwire_secBB == null) {
			throw new ConfigurationException(getNodeInfo()
					+ " requires that the table table: '"
					+ finwire_sec_Table.getName()
					+ "' is an incremental update table.");
		}

		this.customerBB = customerTable.getUpdateBlackBox();
		if (customerBB == null) {
			throw new ConfigurationException(getNodeInfo()
					+ " requires that the table table: '"
					+ customerTable.getName()
					+ "' is an incremental update table.");
		}

		if (!finwire_secBB.isInitialized()) {
			getProject().initializeMeLater(
					this,
					"Finwire Security BlackBox not ready: "
							+ finwire_secBB.getNodeInfo());
			return false; // initialize fail
		}

		if (!customerBB.isInitialized()) {
			getProject().initializeMeLater(this,
					"CustomerBlackBox not ready: " + customerBB.getNodeInfo());
			return false; // initialize fail
		}

		// #################################
		// intit2: cache required parameters
		// #################################

		// account stuff
		// accountBiPerm = accountBB.getInternalPermutation();

		newFinwire_secIDsPerUpdate = finwire_secBB.getNewIDsCountInUpdate(1);
		delFinwire_secIdsPerUpdate = finwire_secBB
				.getDeletedIDsCountInUpdate(1);
		changeFinwire_secIDsPerUpdate = finwire_secBB
				.getChangedIDsCountInUpdate(1);

		// Customer stuff
		cutomerBiPerm = customerBB.getInternalPermutation();
		histUsersIDs = customerBB.getNewIDsCountInUpdate(0);
		newUserIDsPerUpdate = customerBB.getNewIDsCountInUpdate(1);
		delUserIDsPerUpdate = customerBB.getDeletedIDsCountInUpdate(1);
		changeUserIDsPerUpdate = customerBB.getChangedIDsCountInUpdate(1);

		maxUpdates = Math.max(customerTable.getUpdateLastID(),
				finwire_sec_Table.getUpdateLastID());
		// helperPermutations = new BijectivePermutation[maxUpdates + 1];

		// #################################
		// init 3 : create helper resources
		// #################################

		// updateIDOffset = customerBB.getLastUpdateID() -
		// this.getLastUpdateID();
		//
		// if (updateIDOffset < 1) {
		// throw new ConfigurationException(getNodeInfo()
		// + " the number of updates <"
		// + Table.NODE_PARSER_updateLastID + ">="
		// + this.getLastUpdateID()
		// + " must be smaller than the number of updates in the '"
		// + ParentTables.CUSTOMER.tableName
		// + "' tables blackbox, which is: "
		// + customerBB.getLastUpdateID());
		// }

		long FWBeginDate = (TPC_DI_CONSTANTS.PROPERTY.FWBeginDate.get(p))
				.longValue();
		long FWEndDate = (TPC_DI_CONSTANTS.PROPERTY.FWEndDate.get(p))
				.longValue();
		long FWQuarters = (TPC_DI_CONSTANTS.PROPERTY.FWQuarters.get(p))
				.longValue();
		long CMBeginDate = (TPC_DI_CONSTANTS.PROPERTY.CMBeginDate.get(p))
				.longValue();
		long ONE_QUARTER_IN_MILLISECONDS = (TPC_DI_CONSTANTS.PROPERTY.ONE_QUARTER_IN_MILLISECONDS
				.get(p)).longValue();

		int finSecurityUpdatesBeforeFirstCust = (int) ((CMBeginDate - FWBeginDate) / ONE_QUARTER_IN_MILLISECONDS) - 2;
		long remainingFinSecUpdateIDs = finwire_secBB.getLastUpdateID()
				- finSecurityUpdatesBeforeFirstCust;
		histFinwire_secIds = finwire_secBB
				.getMaxID(finSecurityUpdatesBeforeFirstCust);
		double spreadSecIdsPerCustomerUpdateID = ((double) remainingFinSecUpdateIDs * newFinwire_secIDsPerUpdate)
				/ maxUpdates;

		AbstractPDGFRandom r = p.getNewElementRng(t.getProject()
				.getSeedingStrategy().getTableSeed(t.getTableID()));
		r.setSeed(r.nextLong());

		custSecurityCrossProduct = GrowingCrossProduct.newInstance(
				histUsersIDs, histFinwire_secIds, newUserIDsPerUpdate,
				(int) spreadSecIdsPerCustomerUpdateID, maxUpdates);

		deletedHelperPerm_offsets = new long[t.getUpdateLastID() + 1];
		deletedHelperPerm_sizes = new long[t.getUpdateLastID() + 1];

		// for (int i = 0; i < deletedPerm_sizes.length; i++) {
		// deletedPerm_sizes[i] = getMaxID(i);
		// deletedPerm_offsets[i] = getDeletedIDsCountInUpdate(i + 1);
		// changedPerm_offsets[i] = getChangedIDsCountInUpdate(i + 1);

		if (getProject().isClone()) {
			WatchHistoryBlackBox rootsUBB = (WatchHistoryBlackBox) t
					.getProject().getCloneSource().getTable(t.getTableID())
					.getUpdateBlackBox();
			custSecurityCrossProduct = rootsUBB.custSecurityCrossProduct;
			deletedHelperPerm_sizes = rootsUBB.deletedHelperPerm_sizes;
			deletedHelperPerm_offsets = rootsUBB.deletedHelperPerm_offsets;
			deletedCrossProducts = rootsUBB.deletedCrossProducts;
		} else {
			for (int i = 0; i < deletedHelperPerm_offsets.length; i++) {
				deletedHelperPerm_offsets[i] = getNewIDsCountInUpdate(i);
				deletedHelperPerm_sizes[i] = custSecurityCrossProduct
						.getTotalSize(i);
			}
			deletedCrossProducts = new GrowingOffsetPermutation(
					deletedHelperPerm_sizes, deletedHelperPerm_offsets, r);

			custSecurityCrossProduct = GrowingCrossProduct.newInstance(
					histUsersIDs, histFinwire_secIds, newUserIDsPerUpdate,
					(int) spreadSecIdsPerCustomerUpdateID, maxUpdates);

			deletedHelperPerm_offsets = new long[t.getUpdateLastID() + 1];
			deletedHelperPerm_sizes = new long[t.getUpdateLastID() + 1];

			// for (int i = 0; i < deletedPerm_sizes.length; i++) {
			// deletedPerm_sizes[i] = getMaxID(i);
			// deletedPerm_offsets[i] = getDeletedIDsCountInUpdate(i + 1);
			// changedPerm_offsets[i] = getChangedIDsCountInUpdate(i + 1);

			for (int i = 0; i < deletedHelperPerm_offsets.length; i++) {
				deletedHelperPerm_offsets[i] = getNewIDsCountInUpdate(i);
				deletedHelperPerm_sizes[i] = custSecurityCrossProduct
						.getTotalSize(i);
			}
			deletedCrossProducts = new GrowingOffsetPermutation(
					deletedHelperPerm_sizes, deletedHelperPerm_offsets, r);

		}

		// print debug information
		if (!getProject().isClone()) {
			printDebug(finSecurityUpdatesBeforeFirstCust,
					remainingFinSecUpdateIDs, spreadSecIdsPerCustomerUpdateID);
			log.info("initializing WatchHistoryBlackBox of table: '"
					+ t.getName() + "'... done");
		}

		// historical size is a special case. Since no customers can deleted in
		// this update, we can pick a random one to add a customer account to.
		// helperPermutations[0] = BijectivePermutation.newInstance(
		// customerBB.getNewIDsCountInUpdate(0), r);

		// long max;
		// for (int i = 1; i < helperPermutations.length; i++) {
		// // historical size + all newUsers till last update - deleted users
		// // till this update
		// max = customerTable.getSize() + newUserIDsPerUpdate * (i - 1)
		// - delUserIDsPerUpdate * i;
		// helperPermutations[i] = BijectivePermutation.newInstance(max, r);
		// // System.out.println("valid user ids in update " + i + " : " +
		// // (max+1) + " maxUserID till update: " + customerBB.getMaxID(i-1)
		// // +" deltedIdsPerUpdate: " + delUserIDsPerUpdate);
		// }

		// test();

		return true; // success
	}

	public void printDebug(int finSecurityUpdatesBeforeFirstCust,
			long remainingFinSecUpdateIDs,
			double spreadSecIdsPerCustomerUpdateID) {
		StringBuilder sb = new StringBuilder();
		sb.append("\n\nBeginn ")
				.append(WatchHistoryBlackBox.class.getSimpleName())
				.append(" DEBUG output\n===================================");

		sb.append("\nnumber of updateID's in WH and Cust: ").append(
				getLastUpdateID());
		sb.append("\nnumber of updateID's in fin-sec: ").append(
				finwire_sec_Table.getUpdateLastID());
		sb.append(
				"\nnumber of finwire-Sec updates before first customer is created: ")
				.append(finSecurityUpdatesBeforeFirstCust);

		sb.append(
				"\nnumber of remaining finwire-Sec updates after first customer is created: ")
				.append(remainingFinSecUpdateIDs);

		sb.append(
				"\nnumber of  finwire-Sec id's before first customer is created: ")
				.append(histFinwire_secIds);

		sb.append(
				"\nnumber of  finwire-Sec id's after first customer is created per updateID: ")
				.append(spreadSecIdsPerCustomerUpdateID);

		sb.append("\nNumber of userIDs       : ").append(
				customerBB.getMaxID(customerBB.getLastUpdateID()));
		sb.append("\nNumber of sec symbs    : ").append(
				finwire_secBB.getMaxID(finwire_secBB.getLastUpdateID()));
		sb.append("\nNumber of sec symbs per update   : ").append(
				finwire_secBB.getNewIDsCountInUpdate(finwire_secBB
						.getLastUpdateID()));
		sb.append("\nNumber of crossproducts: ").append(
				custSecurityCrossProduct.getTotalSize(maxUpdates));
		sb.append("\nNumber of req wh entrys: ").append(
				getMaxID(getLastUpdateID()));
		sb.append("\nUpdateID offset        : " + updateIDOffset);
		sb.append("\ninternal perm sizes[")
				.append(this.getInternalPermutation()
						.getTotalSizesPerGeneration().length)
				.append("]:\n")
				.append(Arrays.toString(this.getInternalPermutation()
						.getTotalSizesPerGeneration()));
		sb.append("\ndeletedHelperPerm_sizes sizes[")
				.append(deletedHelperPerm_sizes.length + "]:\n")
				.append(Arrays.toString(deletedHelperPerm_sizes));
		sb.append("\ndeletedHelperPerm_offsets[")
				.append(deletedHelperPerm_offsets.length + "]:\n")
				.append(Arrays.toString(deletedHelperPerm_offsets));

		sb.append("\n===================================\nEND ")
				.append(WatchHistoryBlackBox.class.getSimpleName())
				.append(" DEBUG output\n");

		log.debug(sb);
	}

	// @Override
	// public void getUpdates(int updateID, BlockingQueue<Update[]>
	// updatesQueue,
	// int workUnitSize, int workerCount) {
	// Thread t = new WatchHistoryUpdateProducer(this, updateID, updatesQueue,
	// workUnitSize, workerCount);
	// t.start();
	// }

	@Override
	public Update getUpdate(long id, int updateID) {
		return getWatchHistoryUpdate(
				(WatchHistoryUpdate) super.getUpdate(id, updateID), this);
	}

	// @Override
	// protected Update getNewUpdateObject(long id, ACTION action, int updateID,
	// int tableID, long maxIDLastUpdate, long rowsTillLastUpdate,
	// long inUpdateRowID, long rowsThisUpdate, int[] fieldUpdateIDs) {
	// return new WatchHistoryUpdate(id, action, updateID, tableID,
	// maxIDLastUpdate, rowsTillLastUpdate, inUpdateRowID,
	// rowsThisUpdate, fieldUpdateIDs);
	// }
	//
	// @Override
	// protected Update getNewUpdateObject(long id, ACTION action, int updateID,
	// int tableID, long maxIDLastUpdate, long maxRowIDLastUpdate,
	// long currentRow, long rowsInUpdate) {
	// return new WatchHistoryUpdate(id, action, updateID, tableID,
	// maxIDLastUpdate, maxRowIDLastUpdate, currentRow, rowsInUpdate);
	// }
	//
	@Override
	public Update getNewUpdateObject(ACTION action, int updateID,
			long inUpdateRowID, long rowsInUpdate, long rowsTillLastUpdate,
			int tableID, long idx) {
		return new WatchHistoryUpdate(action, updateID, inUpdateRowID,
				rowsInUpdate, rowsTillLastUpdate, tableID, this, idx);
	}

	@Override
	public Update getNewUpdateObject(long id, ACTION action, int updateID,
			long inUpdateRowID, long rowsInUpdate, long rowsTillLastUpdate,
			int tableID) {
		return new WatchHistoryUpdate(id, action, updateID, inUpdateRowID,
				rowsInUpdate, rowsTillLastUpdate, tableID, this);

	}

	private static Update getWatchHistoryUpdate(WatchHistoryUpdate u,
			WatchHistoryBlackBox ubb) {
		u.set(getCustomerSecurityPair(u, ubb));
		// long custID = p.left;
		// long secID = p.right;
		return u;
	}

	/**
	 * retrieves the mapping WatchHistory_ID -> [CustomerID,SecurityID]
	 * 
	 * @param u
	 * @param ubb
	 * @return
	 */
	private static Pair getCustomerSecurityPair(Update u,
			WatchHistoryBlackBox ubb) {
		long id = u.getId();
		int newInWitchUpdateID;

		switch (u.getAction()) {
		case ACTION_NEW:
			newInWitchUpdateID = u.getUpdateID();
			break;
		// all other actions the same
		case ACTION_CHANGE:
		case ACTION_DELETE:
		case IN_FUTURE:
		case NOT_AFFECTED:
			newInWitchUpdateID = ubb.getNewInWhichUpdateID(id);
			break;
		default:
			newInWitchUpdateID = -1;
			switchError(u);
		}

		long newIndexForID = getIndexForNewID(newInWitchUpdateID, id, ubb);
		long crossProductID = ubb.deletedCrossProducts.getPermutation(
				newIndexForID, newInWitchUpdateID);

		// Expensive verification! for debug only
		if (Constants.VALIDATE_MODE) {
			validate(ubb, newInWitchUpdateID, newIndexForID, crossProductID);
		}
		Pair p = ubb.custSecurityCrossProduct.getPair(crossProductID);
		return p;

	}

	public static void validate(WatchHistoryBlackBox ubb,
			int newInWitchUpdateID, long newIndexForID, long crossProductID) {
		if (!(ubb.deletedCrossProducts.isInGenerationOffset(crossProductID,
				newInWitchUpdateID))) {
			// error! is not deleted
			log.warn("WatchHistory Customer/Security pair verification error! idx:"
					+ newIndexForID
					+ "-> ID "
					+ crossProductID
					+ "is not deleted");
		}
	}

	public static void switchError(Update u) {
		throw new RuntimeException(
				"Developer exception! Unhandled update ACTION enum switch case: '"
						+ u.getAction().name()
						+ "'. check UpdateBlackBox.ACTION enum for new values.");
	}

	/**
	 * calculates the index required for getNewID(updateID, index)
	 * 
	 * @param updateID
	 * @param id
	 * @param ubb
	 * @return
	 */
	private static long getIndexForNewID(int updateID, long id,
			UpdateBlackBox ubb) {
		// if(getNewInWhichUpdateID(id)!=updateID){
		// throw new RuntimeException("Wrong updateID");
		// }

		if (updateID > 0) {
			// for (int i = 0; i < 50; i++) {
			// if (id == ubb.getMaxID(i) || (id == ubb.getMaxID(i) + 1)) {
			// log.info("ID:" + id + " updateID:" + updateID
			// + " idx:" + (id - ubb.getMaxID(updateID - 1) - 1)
			// + " histSize:" + ubb.getMaxID(0));
			// }
			//
			// }

			// Idx for updateID>0 started at 1 instead of 0! added -1
			return id - ubb.getMaxID(updateID - 1) - 1;
		}
		// if (id == ubb.getMaxID(0) || id == ubb.getMaxID(0) + 1) {
		// log.info("ID:" + id + " updateID:" + updateID + " idx:"
		// + (id) + " histSize:" + ubb.getMaxID(0));
		// }

		return id;
	}

	// public class WatchHistoryUpdateProducer extends UpdateProducer {
	//
	// public WatchHistoryUpdateProducer(UpdateBlackBox ubb, int updateID,
	// BlockingQueue<Update[]> q, int workUnitSize, int workerCount) {
	// super(ubb, updateID, q, workUnitSize, workerCount);
	// }
	//
	// @Override
	// protected void enqueueUpdate(Update u) {
	// // System.out.println("CustAccBB: id: " + u.getId() + " action: "
	// // +u.getAction() +" " );
	// super.enqueueUpdate(new WatchHistoryUpdate(u));
	// }
	//
	// }

	public class WatchHistoryUpdate extends Update {
		private long securityID = NumberUtils.INT_NOT_SET;
		private long customerID = NumberUtils.INT_NOT_SET;
		public String debugInfo;

		// public WatchHistoryUpdate(Update u, long custID, long secID) {
		// super(u);
		// customerID = custID;
		// securityID = secID;
		// }
		//
		// public WatchHistoryUpdate(Update u) {
		// super(u);
		// }

		public WatchHistoryUpdate(long id, ACTION action, int updateID,
				long inUpdateRowID, long rowsThisUpdate,
				long rowsTillLastUpdate, int tableID,
				UpdateBlackBox updateBlackBox) {
			super(id, action, updateID, inUpdateRowID, rowsThisUpdate,
					rowsTillLastUpdate, tableID, updateBlackBox);
		}

		public WatchHistoryUpdate(ACTION action, int updateID,
				long inUpdateRowID, long rowsThisUpdate,
				long rowsTillLastUpdate, int tableID,
				UpdateBlackBox updateBlackBox, long idx) {
			super(action, updateID, inUpdateRowID, rowsThisUpdate,
					rowsTillLastUpdate, tableID, updateBlackBox, idx);
		}

		@Override
		public void initialize(UpdateBlackBox ubb) {
			super.initialize(ubb);
			set(getCustomerSecurityPair(this, (WatchHistoryBlackBox) ubb));

		}

		public void set(Pair customerSecurityPair) {
			customerID = customerSecurityPair.left;
			securityID = customerSecurityPair.right;

		}

		public void setSecurityID(long securityID) {
			this.securityID = securityID;
		}

		public long getSecurityID() {
			return securityID;
		}

		public void setCustomerID(long customerID) {
			this.customerID = customerID;
		}

		public long getCustomerID() {
			return customerID;
		}

		@Override
		public String toString() {
			return this.getClass().getSimpleName() + "{initialized: "
					+ isInitialized() + " customerID:" + customerID
					+ " securityID:" + securityID + " " + super.toString()
					+ "}";
		}

		// public void setCustomerAccountAction(
		// ACTION action) {
		// this.action = action;
		// }
		//
		// public ACTION getCustomerAccountAction() {
		// return action;
		// }

	}
}
