/*******************************************************************************
 * Copyright (c) 2013, bankmark and/or its affiliates. All rights reserved. 
 * bankmark UG PROPRIETARY/CONFIDENTIAL. Use is subject to license terms.
 *
 *
 ******************************************************************************/
package tpc.di.scheduler;

import java.io.IOException;

import org.apache.log4j.Logger;

import pdgf.core.dataGenerator.UpdateBlackBox;
import pdgf.core.dataGenerator.UpdateBlackBox.ACTION;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.RowDataDTO;
import pdgf.core.dataGenerator.beans.Update;
import pdgf.core.dataGenerator.beans.WorkUnit;
import pdgf.core.dataGenerator.scheduler.MetaScheduler;
import pdgf.core.dataGenerator.scheduler.SchedulerIF;
import pdgf.core.dataGenerator.worker.AbstractWorker;
import pdgf.core.dbSchema.Field;
import pdgf.core.dbSchema.Project;
import pdgf.core.dbSchema.Table;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.util.Constants;
import tpc.di.CustomerAccountBlackBox;
import tpc.di.CustomerAccountBlackBox.CaACTION;
import tpc.di.CustomerAccountBlackBox.CustomerAccountUpdate;
import tpc.di.TPC_DI_CONSTANTS;
import tpc.di.scheduler.CustomerMgmtScheduler.TableFieldUpdateTripple;

/**
 * 
 * * this worker creates its own update object instead of the
 * {@link UpdateBlackBox}.UpdateProducer or the scheduler. The reason is: the
 * default UpdateProducer is not capable of generating "dumps". To achieve a
 * more even CPU utilization we parallelize the Update object generation
 * overhead by doing it within the worker itself.<br/>
 * The worker is responsible for generating its part of the Projects data. Is
 * responsible for correctly seeding the Random Number Generators, creating the
 * Generation context an delegating generated data between generators and Output
 * 
 * @author Michael Frank
 * @version 1.1 Aug 29 2011
 * 
 */
public final class CustomerMgmtUpdateRowWorker extends AbstractWorker {

	private final Logger log = Logger
			.getLogger(CustomerMgmtUpdateRowWorker.class);

	private static final boolean DEBUG = false;

	// // Worker context info
	// private final StringBuilder progressInformation = new StringBuilder();

	// private long workUnitRowStart;
	// private long workUnitRowStop;

	private long lastStatusOutputTime = 0;

	private RowDataDTO[] rowDatas_;
	private RowDataDTO rowData_;
	private FieldValueDTO[] fieldValues_;
	// private Update currentCachedUpdate;

	private CustomerAccountBlackBox updateBB_Account;
	// private long currentAccountMaxID = -1;
	// private long currentUpdateID = -1;

	// private TableFieldUpdateTripple[] tableFieldUpdateTripples;

	// private long currentCustomerMaxID;

	private UpdateBlackBox updateBB_Customer;

	private UpdateBlackBox updateBB_CustomerMgmtHelper;

	// private CustomerAccountUpdate updateCustomerMgmtHelper_;
	//
	// private CustomerAccountUpdate updateAccount_;
	//
	// private CustomerAccountUpdate updateCustomer_;

	private RowDataDTO[] rowDataDTOCache;

	private Table accountTable;
	private Table customerTable;
	private Table customerMgmtTable;
	private Table customerMgmtHelperTable;

	private int ACCOUNT_TABLE_ID;
	private int CUSTOMER_TABLE_ID;
	private int CUSTMGMTHELPER_TABLE_ID;

	// private long currentAccountID;

	// private long currentCustomerID;

	// private long currentCustomerMgmtHelperMaxID;

	// private Update[] currentUpdates;

	/**
	 * Create new Worker
	 * 
	 * @param p
	 *            the Project this worker belongs to
	 * @param workerCount
	 *            number of threads.
	 * @param workerID
	 *            of this thread between [1, threadCount]
	 * @param metaScheduler
	 * @param withoutDeletedIDs
	 * @throws ConfigurationException
	 */
	public CustomerMgmtUpdateRowWorker(int workUnitMaxSize, Project p,
			int workerCount, int workerID, SchedulerIF scheduler,
			MetaScheduler metaScheduler) throws ConfigurationException {
		super(workUnitMaxSize, p, workerCount, workerID, scheduler,
				metaScheduler);

		accountTable = p.getTable(TPC_DI_CONSTANTS.TABLE_ACCOUNT);

		customerTable = p.getTable(TPC_DI_CONSTANTS.TABLE_CUSTOMER);
		customerMgmtHelperTable = p
				.getTable(TPC_DI_CONSTANTS.TABLE_CustomerMgmtHelper);
		customerMgmtTable = p.getTable(TPC_DI_CONSTANTS.TABLE_CUSTOMERMGMT);

		if (accountTable == null) {
			throw new ConfigurationException(
					" this worker requires a table of type "
							+ Table.Type.Update.getType() + " with the name: '"
							+ TPC_DI_CONSTANTS.TABLE_ACCOUNT + "'");
		}

		if (customerTable == null) {
			throw new ConfigurationException(
					" this worker requires a table of type "
							+ Table.Type.Update.getType() + " with the name: '"
							+ TPC_DI_CONSTANTS.TABLE_CUSTOMER + "'");
		}
		if (customerTable == null) {
			throw new ConfigurationException(
					" this worker requires a table of type "
							+ Table.Type.Update.getType() + " with the name: '"
							+ TPC_DI_CONSTANTS.TABLE_CUSTOMER + "'");
		}

		if (customerMgmtHelperTable == null) {
			throw new ConfigurationException(
					" this worker requires a table of type "
							+ Table.Type.Update.getType() + " with the name: '"
							+ TPC_DI_CONSTANTS.TABLE_CustomerMgmtHelper + "'");
		}

		ACCOUNT_TABLE_ID = accountTable.getTableID();
		CUSTOMER_TABLE_ID = customerTable.getTableID();
		CUSTMGMTHELPER_TABLE_ID = customerMgmtHelperTable.getTableID();
		updateBB_Account = (CustomerAccountBlackBox) accountTable
				.getUpdateBlackBox();
		updateBB_Customer = customerTable.getUpdateBlackBox();
		updateBB_CustomerMgmtHelper = customerMgmtHelperTable
				.getUpdateBlackBox();

		rowDataDTOCache = new RowDataDTO[CaACTION.values().length];
		for (CaACTION action : CaACTION.values()) {
			rowDataDTOCache[action.ordinal()] = initRowDataDTO(p, action);
		}
	}

	protected RowDataDTO initRowDataDTO(Project p, CaACTION action) {
		TableFieldUpdateTripple[] tfutripple = action
				.getTableFieldUpdateTripple();

		// some actions may not contain a TableFieldUpdateTripple, like
		// ACTION.IN_FUTURE
		if (tfutripple != null) {
			FieldValueDTO[] fvdtos = new FieldValueDTO[tfutripple.length];

			for (int i = 0; i < fvdtos.length; i++) {
				fvdtos[i] = p.getTable(tfutripple[i].tableID)
						.getField(tfutripple[i].fieldID).getNewFieldValueDTO();
			}
			RowDataDTO rdto = new RowDataDTO();
			rdto.fieldValues = fvdtos;
			return rdto;
		}
		return null;
	}

	protected CustomerAccountUpdate newCustMgmtHelperUpdate(long id_ACC,
			int updateID, CaACTION actionID, long rowsThisUpdate,
			long currentRow) {

		// Id equals row in updateID 0, as CustomerMgmtHelper only contains
		// "NEW" actions.
		// id equals row + maxID last updateID for all updateIDs >0
		long id = currentRow
				+ (updateID > 0 ? updateBB_CustomerMgmtHelper
						.getMaxID(updateID - 1) + 1 : 0);
		// log.warn("CmgmtWorker: currentRow:"
		// + currentRow
		// + " maxIDLast:"
		// + (updateID > 0 ? updateBB_CustomerMgmtHelper
		// .getMaxID(updateID - 1) : "NAN") + " ID: " + id
		// + " AccID: " + id_ACC + " updateID: " + updateID + " action: "
		// + actionID);

		CustomerAccountUpdate updateCustomerMgmtHelper = updateBB_Account.new CustomerAccountUpdate(
				updateBB_CustomerMgmtHelper.getUpdate(id, updateID));

		// long max_ACC = updateBB_Account.getMaxID(updateID);
		// long max_Helper = updateBB_CustomerMgmtHelper.getMaxID(updateID);
		// System.out.println("updateID:" + updateID + " row: " + currentRow
		// + "max-ID_ACC " + max_ACC + " = max-ID_Helper " + max_Helper
		// + " ? -> " + (max_ACC == max_Helper ? "match" : "MISMATCH")
		// + "\n ubbACC=" + updateBB_Account + "\n ubbHlp="
		// + updateBB_CustomerMgmtHelper);

		updateCustomerMgmtHelper.setCustomerAccountAction(actionID);
		updateCustomerMgmtHelper.setUpdateID(updateID);
		updateCustomerMgmtHelper.setInUpdateRowID(currentRow);
		// updateCustomerMgmtHelper.setMaxIDLastUpdate(currentCustomerMgmtHelperMaxID);
		updateCustomerMgmtHelper.setRowsThisUpdate(rowsThisUpdate);
		updateCustomerMgmtHelper.initialize(updateBB_CustomerMgmtHelper);
		return updateCustomerMgmtHelper;
	}

	protected CustomerAccountUpdate newAccountUpdate(long currentAccountID,
			int updateID, CaACTION actionID, long rowsThisUpdate, long rowStart) {
		CustomerAccountUpdate updateAccount = (CustomerAccountUpdate) updateBB_Account
				.getUpdate(currentAccountID, updateID);
		updateAccount.setCustomerAccountAction(actionID);
		updateAccount.setUpdateID(updateID);
		updateAccount.setInUpdateRowID(rowStart);
		// updateAccount.setMaxIDLastUpdate(currentAccountMaxID);
		updateAccount.setRowsThisUpdate(rowsThisUpdate);
		updateAccount.initialize(updateBB_Account);
		return updateAccount;
	}

	protected CustomerAccountUpdate newCustomerUpdate(long currentCustomerID,
			int updateID, CaACTION actionID, long rowsThisUpdate, long rowStart) {
		CustomerAccountUpdate updateCustomer = updateBB_Account.new CustomerAccountUpdate(
				updateBB_Customer.getUpdate(currentCustomerID, updateID));

		updateCustomer.setCustomerAccountAction(actionID);
		updateCustomer.setUpdateID(updateID);
		updateCustomer.setInUpdateRowID(rowStart);
		// updateCustomer.setMaxIDLastUpdate(currentCustomerMaxID);
		updateCustomer.setRowsThisUpdate(rowsThisUpdate);
		updateCustomer.initialize(updateBB_Customer);
		return updateCustomer;
	}

	
	
	protected final void doWorkUnit(WorkUnit workUnit) throws IOException {

		// if(DEBUG)
		// workUnitStartTime = System.currentTimeMillis();

		// prepare generation context
		// generationContext.setRows(workUnitRowStop - workUnitRowStart + 1);

		// updateID changed, update cached stuff
		// if (currentUpdateID != updateID) {
		// currentUpdateID = updateID;
		// // currentAccountMaxID = updateBB_Account.getMaxID(updateID - 1);
		// // currentCustomerMaxID = updateBB_Customer.getMaxID(updateID - 1);
		// // currentCustomerMgmtHelperMaxID = updateBB_CustomerMgmtHelper
		// // .getMaxID(updateID - 1);
		// }
		CustomerMgmtWorkunit baseWU = ((CustomerMgmtWorkunit) workUnit);

		for (int i = 0; i < baseWU.subWus.length; i++) {
			CustomerMgmtWorkunit customerMgmtWu = (CustomerMgmtWorkunit) baseWU.subWus[i];
			long currentRow = customerMgmtWu.rowStart;
			// workUnitRowStop = workUnit.rowStop;
			int updateID = customerMgmtWu.updateID;

			if (customerMgmtWu.tableID < 0) {
				throw new RuntimeException(
						"customerMgmtWu.tableID was negative. cannot procced without a valid table");
			}
			CaACTION action = customerMgmtWu.action;

			// int actionID = action.getActionID();
			long currentID = -1 ;
			
			 //IDX and action decide on the real id: ubb.get<ACTION>(updateid, idx)
			long currentIDX= customerMgmtWu.sortingID;
			
			// ID=currentRow as updatePercentage==100 for helperTable
			CustomerAccountUpdate customerUpdate = null, accountUpdate = null;
			
			// System.out.println("currentID: " + currentID+ " action: " +
			// action);
			switch (action) {
			case NEW:
				currentID=updateBB_Account.getNewID(updateID, currentIDX);
				accountUpdate = newAccountUpdate(currentID, updateID, action,
						customerMgmtWu.rowsThisUpdate, currentRow);

				customerUpdate = newCustomerUpdate(
						accountUpdate.getCustomerID(), updateID, action,
						customerMgmtWu.rowsThisUpdate, currentRow);

				if (Constants.VALIDATE_MODE) {
					verifyUpdateID(updateID, accountUpdate);
					verifyUpdateID(updateID, customerUpdate);
					verifyAction(accountUpdate, updateBB_Account,
							ACTION.ACTION_NEW);
					verifyAction(customerUpdate, updateBB_Customer,
							ACTION.ACTION_NEW);
				}

				break;
			case INACT:
				currentID=updateBB_Customer.getDeletedID(updateID, currentIDX);
				customerUpdate = newCustomerUpdate(currentID, updateID, action,
						customerMgmtWu.rowsThisUpdate, currentRow);

				if (Constants.VALIDATE_MODE) {
					verifyUpdateID(updateID, customerUpdate);
					verifyAction(customerUpdate, updateBB_Customer,
							ACTION.ACTION_DELETE);
				}

				break;
			case UPDCUST:
				currentID=updateBB_Customer.getChangedID(updateID, currentIDX);
				customerUpdate = newCustomerUpdate(currentID, updateID, action,
						customerMgmtWu.rowsThisUpdate, currentRow);
				if (Constants.VALIDATE_MODE) {
					verifyUpdateID(updateID, customerUpdate);
					verifyAction(customerUpdate, updateBB_Customer,
							ACTION.ACTION_CHANGE);
				}
				break;
			case ADDACCT:
				currentID=updateBB_Account.getNewID(updateID, currentIDX);
				accountUpdate = newAccountUpdate(currentID, updateID, action,
						customerMgmtWu.rowsThisUpdate, currentRow);
				if (Constants.VALIDATE_MODE) {
					verifyUpdateID(updateID, accountUpdate);
					verifyAction(accountUpdate, updateBB_Account,
							ACTION.ACTION_NEW);
				}
				break;
			case UPDACCT:
				currentID=updateBB_Account.getChangedID(updateID, currentIDX);
				accountUpdate = newAccountUpdate(currentID, updateID, action,
						customerMgmtWu.rowsThisUpdate, currentRow);
				if (Constants.VALIDATE_MODE) {
					verifyUpdateID(updateID, accountUpdate);
					verifyAction(accountUpdate, updateBB_Account,
							ACTION.ACTION_CHANGE);
				}
				break;
			case CLOSEACCT:
				currentID=updateBB_Account.getDeletedID(updateID, currentIDX);
				accountUpdate = newAccountUpdate(currentID, updateID, action,
						customerMgmtWu.rowsThisUpdate, currentRow);
				if (Constants.VALIDATE_MODE) {
					verifyUpdateID(updateID, accountUpdate);
					verifyAction(accountUpdate, updateBB_Account,
							ACTION.ACTION_DELETE);
				}
				break;
			}
			CustomerAccountUpdate customerMgmtHelperUpdate = newCustMgmtHelperUpdate(
					currentID, updateID, action, customerMgmtWu.rowsThisUpdate,
					currentRow);
			
			RowDataDTO rowData = rowDataDTOCache[action.ordinal()];

			generateRow(rowData, customerUpdate, accountUpdate,
					customerMgmtHelperUpdate, currentRow,
					customerMgmtWu.tableFieldUpdateTripple);

			append(rowData, baseWU.sortingID);

		}
		// StringBuilder sb = new StringBuilder("flushing " +
		// baseWU.subWUs.length
		// + " rows. sid:" + baseWU.sortingID + " rows:");
		// for (int i = 0; i < baseWU.subWUs.length; i++) {
		// sb.append(baseWU.subWUs[i].rowStart).append(", ");
		// }
		// System.out.println(sb);
		flush(baseWU.sortingID);
	}

	private void verifyUpdateID(int updateID, CustomerAccountUpdate u) {
		if (u.getUpdateID() != updateID) {
			throw new IllegalArgumentException(
					"VALIDATION_MODE FATAL ERROR CustomerAccountUpdate Table "
							+ getProject().getTable(u.getTableID()).getName()
							+ "'  updateID missmatch update.getUpdateID():"
							+ u.getUpdateID() + " != updateID:" + updateID
							+ ". " + u);
		}
	}

	private void verifyAction(CustomerAccountUpdate customerUpdate,
			UpdateBlackBox b, ACTION action) {
		ACTION verify = b.isAction(customerUpdate.getId(),
				customerUpdate.getUpdateID());
		if (verify != action) {
			throw new IllegalArgumentException(
					"VALIDATION_MODE FATAL ERROR CustomerAccountUpdate ACTION Table: '"
							+ b.getParent().getName() + "'. Action is: "
							+ verify + " but should be: " + action + ".\n"
							+ customerUpdate + "\n" + b);
		}
	}

	private final void generateRow(RowDataDTO rowData,
			CustomerAccountUpdate customerUpdate,
			CustomerAccountUpdate accountUpdate,
			CustomerAccountUpdate customerMgmtHelperUpdate, long currentRow,
			TableFieldUpdateTripple[] tableFieldUpdateTripples)
			throws IOException {

		FieldValueDTO[] fieldValues = rowData.fieldValues;
		// update shared objects
		generationContext_cached.setCurRow(currentRow);
		rowData.setRow(currentRow);

		// most inner loop: iterate over fields in row
		Field[] currentCachedFields = null;
		int[] currentFieldUpdateIDS = null;
		int tableID, fieldID, lastTableID = -1;
		// System.out.println("Action:" + ((CustomerMgmtWorkunit)
		// workUnit).action);
		Update currentUpdate = null;
		for (int i = 0; i < tableFieldUpdateTripples.length; i++) {
			tableID = tableFieldUpdateTripples[i].tableID;
			fieldID = tableFieldUpdateTripples[i].fieldID;

			// update stuff.
			if (tableID != lastTableID) {
				lastTableID = tableID;

				if (tableID == ACCOUNT_TABLE_ID) {
					currentUpdate = accountUpdate;
					currentCachedFields = accountTable.getFields();

				} else if (tableID == CUSTOMER_TABLE_ID) {
					currentUpdate = customerUpdate;
					currentCachedFields = customerTable.getFields();

				} else if (tableID == CUSTMGMTHELPER_TABLE_ID) {
					currentUpdate = customerMgmtHelperUpdate;
					currentCachedFields = customerMgmtHelperTable.getFields();

				} else {
					// something is not right
					System.err.println("Table missmatch for tableID: "
							+ tableID);
				}

				currentFieldUpdateIDS = currentUpdate.getFieldUpdateIDs();
				generationContext_cached.setUpdate(currentUpdate);

			}

			// now generate field
			fieldValues[i].setUpdateInfo(currentUpdate.getUpdateID(),
					currentFieldUpdateIDS[fieldID]);

			currentCachedFields[fieldID].getGenerator().getNextValue(
					currentUpdate.getId(), currentFieldUpdateIDS[fieldID],
					generationContext_cached, fieldValues[i]);
			// System.out.print(fieldValues[i].toString() + ";");

			// DEBUG PRINT
			// if(fieldValues[i].getField().getFieldID() != fieldID ||
			// fieldValues[i].getField().getParent().getTableID() != tableID){
			// System.out.println("ERROR! field missmatch");
			// }
			// System.out.print(tableID+":"+fieldID+ "='" +
			// (fieldValues[i].getValue() instanceof char[]?
			// String.valueOf((char
			// [])fieldValues[i].getValue()):fieldValues[i].getValue() ) +
			// "',");
		}
		// System.out.println();
	}

	// private void updateWuProgressInfo() {
	// // update Progress information
	// if (isLogStatistics()) {
	// if ((System.currentTimeMillis() - lastStatusOutputTime) >
	// Constants.GENERATION_PROGRESS_UPDATE_INTERVALL) {
	// // updateStatistics();
	// lastStatusOutputTime = System.currentTimeMillis();
	// progressInformation.setLength(0); // reset
	// progressInformation.append("Node: ");
	// progressInformation.append(getNodeID());
	// progressInformation.append(" ");
	// progressInformation.append((getWorkerID()));
	// progressInformation.append("/");
	// progressInformation.append(getWorkerCount());
	// progressInformation.append("\" Status cur. workunit: ");
	// progressInformation.append("s elapsed: ");
	// progressInformation.append((getTimeElapsedWU() / 1000));
	// progressInformation.append("s current row: ");
	// progressInformation.append(currentRowID);
	// progressInformation.append(" Overall time:");
	// progressInformation
	// .append((System.currentTimeMillis() - getWorkerStartTime()) / 1000);
	// progressInformation.append("s");
	// log.info(progressInformation);
	// }
	// }
	// }

	@Override
	protected void initialize_() {
	}

	@Override
	public WorkUnit getNewWorkUnit() {
		return new CustomerMgmtWorkunit();
	}
}
