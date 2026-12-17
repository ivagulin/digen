/*******************************************************************************
 * Copyright (c) 2013, bankmark and/or its affiliates. All rights reserved. 
 * bankmark UG PROPRIETARY/CONFIDENTIAL. Use is subject to license terms.
 *
 *
 ******************************************************************************/
package tpc.di.scheduler;

import java.util.ArrayList;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;

import org.apache.log4j.Logger;

import pdgf.Controller;
import pdgf.common.events.UpdateProgress;
import pdgf.common.util.xml.XMLUtil;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.UpdateBlackBox;
import pdgf.core.dataGenerator.beans.Update;
import pdgf.core.dataGenerator.beans.WorkUnit;
import pdgf.core.dataGenerator.scheduler.DefaultScheduler;
import pdgf.core.dataGenerator.scheduler.MetaScheduler;
import pdgf.core.dataGenerator.scheduler.Partition;
import pdgf.core.dataGenerator.scheduler.SchedulerIF;
import pdgf.core.dataGenerator.worker.AbstractWorker;
import pdgf.core.dbSchema.Field;
import pdgf.core.dbSchema.Project;
import pdgf.core.dbSchema.Table;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Scheduler;
import pdgf.util.Constants;
import pdgf.util.math.BijectivePermutation;
import tpc.di.CustomerAccountBlackBox;
import tpc.di.TPC_DI_CONSTANTS;

/**
 * 
 * @author Michael Frank
 * @version 0.5 Aug 25 2011
 */
public class CustomerMgmtScheduler extends Scheduler {

	private final Logger log = Logger.getLogger(DefaultScheduler.class);
	private Table accountTable;
	private Table customerTable;

	private static final boolean DEBUG = false;

	public static final String NODE_PARSER_columnOrdering = "columnOrdering";
	public static final String NODE_PARSER_columnOrdering_desc = "TableName:fieldName,TableName:fieldName";

	// private static ConcurrentHashMap<Update, Update> cache = new
	// ConcurrentHashMap<UpdateBlackBox.Update, UpdateBlackBox.Update>();
	private BlockingQueue<WorkUnit> workQueue;
	private Producer producer;

	public CustomerMgmtScheduler() throws ConfigurationException {
		super(
				Constants.CONCURRENT_SCHED_DEFAULT_WORKUNIT_SIZE,
				"This Scheduler does not require any disk read I/O or Network I/O.",
				true);
	}

	public WorkUnit getNextWorkunit(int workerID, WorkUnit wu) {
		// WorkUnit next = null;
		if (DEBUG) {
			log.trace(this.getClass().getName() + " worker: " + workerID
					+ " asked for a workunit. ");
		}

		try {
			return workQueue.take();
		} catch (InterruptedException e) {
			log.fatal(e);
		}

		return null;
		// wu.set(next);
		// if (DEBUG)
		// log.debug(this.getClass().getName()+" worker: " + workerID
		// + " got Workunit: " + wu.toString());
	}

	public void start() {
		super.start();
		// workQueue = new SynchronousQueue<WorkUnit>();
		workQueue = Constants.BLOCKING_QUEUES_STRATEGY.getDefaultInstance(
				Constants.CONCURRENT_SCHED_QUEUE_SIZE_PER_WORKER
						* getWorkerCount(), WorkUnit.class);

		producer = new Producer(workQueue, getWorkunitSize());
		producer.start();
	}

	public void stop() {

		if (producer != null)
			producer.stopMe();

		super.stop();
	}

	public void pause() {
	}

	public boolean isPauseSupported() {
		return false;
	}

	public UpdateProgress getProgress() {
		return null;
	}

	@Override
	public void schedulerWorkUnitChanged(Partition schedulerWU) {
	}

	@Override
	public AbstractWorker getNewSchedulerWorker(Project p, int workerCount,
			int workerID, SchedulerIF scheduler, MetaScheduler metaScheduler)
			throws ConfigurationException {
		// return new CachingUpdateRowWorker(p, workerCount, workerID,
		// scheduler,
		// metaScheduler);
		return new CustomerMgmtUpdateRowWorker(getWorkunitSize(), p,
				workerCount, workerID, scheduler, metaScheduler);
	}

	public Class getSchedulerWorkerClass() {
		// return CachingUpdateRowWorker.class;
		return CustomerMgmtUpdateRowWorker.class;
	}

	@Override
	public void initialize(int workers) throws ConfigurationException,
			XmlException {

		if (!this.getParent().getName()
				.equals(TPC_DI_CONSTANTS.TABLE_CUSTOMERMGMT)) {
			throw new ConfigurationException(XMLUtil.getXmlNodePath(this
					.getXmlNode())
					+ " this scheduler can only be child of table: '"
					+ TPC_DI_CONSTANTS.TABLE_CUSTOMERMGMT + "'");
		}
		accountTable = getProject().getTable(TPC_DI_CONSTANTS.TABLE_ACCOUNT);
		customerTable = getProject().getTable(TPC_DI_CONSTANTS.TABLE_CUSTOMER);

		if (accountTable == null) {
			throw new ConfigurationException(XMLUtil.getXmlNodePath(this
					.getXmlNode())
					+ " this scheduler requires a table of type "
					+ Table.Type.Update.getType()
					+ " with the name: '"
					+ TPC_DI_CONSTANTS.TABLE_ACCOUNT + "'");
		}

		if (customerTable == null) {
			throw new ConfigurationException(XMLUtil.getXmlNodePath(this
					.getXmlNode())
					+ " this scheduler requires a table of type "
					+ Table.Type.Update.getType()
					+ " with the name: '"
					+ TPC_DI_CONSTANTS.TABLE_CUSTOMER + "'");
		}
		initCmgmtActionEnum();
	}

	private void initCmgmtActionEnum() throws ConfigurationException {
		for (CustomerAccountBlackBox.CaACTION action : CustomerAccountBlackBox.CaACTION
				.values()) {
			// ACTION.IN_FUTURE and ACTION.NOT_AFFECTED have no columnLayout

			if (action.columnLayout != null) {
				action.tableFieldUpdateTripple = parseColumnLayout(action.columnLayout);
			}
		}
	}

	private TableFieldUpdateTripple[] parseColumnLayout(String text)
			throws ConfigurationException {
		ArrayList<TableFieldUpdateTripple> tmpfields = new ArrayList<TableFieldUpdateTripple>();
		String[] tableFieldTupels = text.trim().split(",");
		Project p = getProject();
		for (int i = 0; i < tableFieldTupels.length; i++) {
			String[] tableFieldTupel = tableFieldTupels[i].trim().split(":");
			if (tableFieldTupel == null || tableFieldTupel.length < 2) {
				throw new ConfigurationException(
						"Format error at "
								+ (i + 1)
								+ " tupel. Expected format: 'tableName:fieldName,tableName:fieldName,...'");
			}
			String tableName = tableFieldTupel[0];
			String fieldName = tableFieldTupel[1];

			Table t = p.getTable(tableName);
			if (t == null) {
				throw new ConfigurationException("Table '" + tableName
						+ "' does not exist");
			}
			Field f = t.getField(fieldName);
			if (f == null) {
				throw new ConfigurationException("Field '" + fieldName
						+ "' does not exist in table '" + tableName + "'");
			}
			tmpfields.add(new TableFieldUpdateTripple(t.getTableID(), f
					.getFieldID()));
		}
		return tmpfields.toArray(new TableFieldUpdateTripple[1]);
	}

	@Override
	protected void initStage0_configParsers() {
	}

	class Producer extends Thread {
		private Thread thr;
		private final BlockingQueue<WorkUnit> queue;
		AtomicBoolean finished = new AtomicBoolean(false);
		private boolean notStoped = true;;
		private final int workUnitSize;
		private CustomerMgmtWorkunit[] updates;
		private int pos = 0;
		private int sortingID;
		private int updatesCache_pos;

		public Producer(BlockingQueue<WorkUnit> q, int workUnitSize) {
			queue = q;
			thr = this;
			this.workUnitSize = workUnitSize;
			this.setName(this.getClass().getName());
			this.updates = new CustomerMgmtWorkunit[workUnitSize];
		}

		public void stopMe() {
			notStoped = false;
		}

		public boolean finished() {
			return finished.get();
		}

		// private class ColumnOrderingNodeParser extends Parser<Generator> {
		//
		// public ColumnOrderingNodeParser(boolean required, boolean used,
		// Generator parent) throws ConfigurationException {
		// super(required, used, NODE_PARSER_columnOrdering, parent,
		// NODE_PARSER_columnOrdering_desc);
		// }
		//
		// @Override
		// protected void parse(Node node) throws XmlException {
		//
		// ArrayList<TableFieldUpdateTripple> tmpfields = new
		// ArrayList<TableFieldUpdateTripple>();
		// String text;
		//
		// if (node == null || (text = node.getTextContent()) == null) {
		// if (this.isRequired()) {
		// error(node, " must not be empty.");
		// }
		// } else {
		// // try {
		// // fields = parseColumnLayout(text);
		// // } catch (ConfigurationException e) {
		// // error(node, e.getMessage());
		// // }
		// }
		// }
		// }

		private TableFieldUpdateTripple[] cloneTableFieldUpdateTripple(
				TableFieldUpdateTripple[] tableFieldUpdateTripple) {
			TableFieldUpdateTripple[] tmp = new TableFieldUpdateTripple[tableFieldUpdateTripple.length];
			for (int i = 0; i < tmp.length; i++) {
				tmp[i] = new TableFieldUpdateTripple(tableFieldUpdateTripple[i]);
			}
			return tmp;
		}

		public void run() {
			if (DEBUG) {
				log.trace(" ProducerThread started...");
			}
			notStoped = true;
			finished.set(false);

			sortingID = 0;

			final Partition schedWU = getCurrentSchedulerWU();
			final int tableID = schedWU.tableID;
			final int updateID = schedWU.updateID;

			Table parentTable = getProject().getTable(tableID);

			final UpdateBlackBox c_updateBB = customerTable.getUpdateBlackBox();
			final CustomerAccountBlackBox a_updateBB = (CustomerAccountBlackBox) accountTable
					.getUpdateBlackBox();

			long time = System.currentTimeMillis();

			// long[] c_newIDs = c_updateBB.getNewIDs(updateID);
			long c_changeIDsCount = c_updateBB
					.getChangedIDsCountInUpdate(updateID);
			long c_delIDsCount = c_updateBB
					.getDeletedIDsCountInUpdate(updateID);
			long a_newIDsCount = a_updateBB.getNewIDsCountInUpdate(updateID);
			long a_changeIDsCount = a_updateBB
					.getChangedIDsCountInUpdate(updateID);
			long a_delIDsCount = a_updateBB
					.getDeletedIDsCountInUpdate(updateID);

			// System.out.println("c_upIDs [" + c_upIDs.length + "]");
			// System.out.println("c_delIDs [" + c_delIDs.length + "]");
			// System.out.println("a_newIDs [" + a_newIDs.length + "]");
			// System.out.println("a_upIDs [" + a_upIDs.length + "]");
			// System.out.println("a_delIDs [" + a_delIDs.length + "]");

			// int offset = c_newIDs.length;
			// long minCID = c_newIDs[0];
			// long maxCID = c_newIDs[offset - 1];
			// long[] a_newIDs_TMP = new long[a_newIDs.length];
			//
			// for (int i = 0; i < c_newIDs.length; i++) {
			// System.out.print(c_newIDs[i] + ", ");
			// }
			//
			// System.out.println("\nminCID: " + minCID + " maxCID:" +
			// maxCID
			// + " updateID: " + updateID);
			// for (int i = 0; i < a_newIDs.length; i++) {
			// long A_ID = a_newIDs[i];
			// long C_ID_of_A = a_updateBB.getCustomerIDForAccountID(A_ID);
			//
			//
			// boolean isDeleted = c_updateBB.isAlreadyDeleted(C_ID_of_A,
			// updateID-1);
			// System.out.println("a_newIDs[" + i + "]=" + A_ID + "->"
			// + C_ID_of_A +
			// (isDeleted?" \tERROR! this Customer is already deleted!!!!!!!!!!!!!!!!!!!!!!!!!":""));
			//
			//
			//
			// if (C_ID_of_A >= minCID && C_ID_of_A <= maxCID) {
			// a_newIDs_TMP[(int) (C_ID_of_A - minCID)] = A_ID;
			// } else {
			// a_newIDs_TMP[offset++] = A_ID;
			// }
			// }

			long offest_newCust = c_updateBB.getNewIDsCountInUpdate(updateID);
			long offest_newCustAndAccount = a_newIDsCount;
			long offset_A_Change = offest_newCustAndAccount + a_changeIDsCount;
			long offset_A_Delete = offset_A_Change + a_delIDsCount;
			long offset_C_Change = offset_A_Delete + c_changeIDsCount;
			long offset_C_Delete = offset_C_Change + c_delIDsCount;

			long rowsThisUpdate = c_delIDsCount + c_changeIDsCount
					+ a_delIDsCount + a_changeIDsCount + a_newIDsCount;
			if (Constants.VALIDATE_MODE && Constants.VALIDATE_MODE_VERBOSE) {

				log.warn("VALIDATION_MODE info: offsets{" + "\n\toffest_new: "
						+ offest_newCust + "\n\toffest_newCustAndAccount: "
						+ offest_newCustAndAccount + "\n\toffset_A_Change: "
						+ offset_A_Change + "\n\toffset_A_Delete: "
						+ offset_A_Delete + "\n\toffset_C_Change: "
						+ offset_C_Change + "\n\toffset_C_Delete: "
						+ offset_C_Delete + "\n\tRowsThisUpdate:"
						+ rowsThisUpdate + "}");
			}

			// System.out.println(parentTable.getName() + " update: " +
			// updateID + " rows: " +rowsThisUpdate );

			AbstractPDGFRandom rng = getNewElementRng(getProject()
					.getSeedingStrategy().getUpdateSeed(updateID, 0, tableID));

			BijectivePermutation actionPerm = BijectivePermutation.newInstance(
					rowsThisUpdate, rng);

			long permVal;
		//	long id = -1;
			long idx=-1;
			CustomerAccountBlackBox.CaACTION action = CustomerAccountBlackBox.CaACTION.NEW;

			long newPos = 0, addAccPos = 0;
			for (long currentRow = 0; currentRow < rowsThisUpdate; currentRow++) {

				permVal = actionPerm.getPermutation(currentRow);

				// NEW customers are generated over new Accounts. As there
				// are more new Accunts per update than customers, the "NEW"
				// generation uses the account id as the primary generation
				// ID and uses the CustomerAccountUpdateBlackBox to
				// determine the corresponding c_id for every a_id
				if (permVal < offest_newCustAndAccount) {

					/*
					 * use counters newPos and addAccPos instead of permVal as
					 * index to achieve sorted output
					 */
					if (addAccPos < offest_newCust) {
						action = CustomerAccountBlackBox.CaACTION.NEW;
						idx = addAccPos++; // idx is of ACCOUNT
					//	id = a_updateBB.getNewID(updateID, idx);
					} else {
						action = CustomerAccountBlackBox.CaACTION.ADDACCT;
						idx = addAccPos++; // idx is of ACCOUNT
						//id = a_updateBB.getNewID(updateID, idx);

					}
					// System.out.println("SCHEDULER: uid:" + updateID
					// + " idx: " + idx + " -> a_id: " + id
					// + " acction: " + action);
					// if (a_updateBB.isFirstAccountOfCustomer(id,
					// updateID)) {
					// action = CmgmtAction.NEW;
					// } else {
					// action = CmgmtAction.ADDACCT;
					// }

				} else if (permVal < offset_A_Change) {
					action = CustomerAccountBlackBox.CaACTION.UPDACCT;
					idx = permVal - offest_newCustAndAccount;
					//id = a_updateBB.getChangedID(updateID, idx);
				} else if (permVal < offset_A_Delete) {
					action = CustomerAccountBlackBox.CaACTION.CLOSEACCT;
					idx = permVal - offset_A_Change;
					//id = a_updateBB.getDeletedID(updateID, idx);
				} else if (permVal < offset_C_Change) {
					action = CustomerAccountBlackBox.CaACTION.UPDCUST;
					idx = permVal - offset_A_Delete;
					//id = c_updateBB.getChangedID(updateID, idx);
				} else if (permVal < offset_C_Delete) {
					action = CustomerAccountBlackBox.CaACTION.INACT;
					idx = permVal - offset_C_Change;
					//id = c_updateBB.getDeletedID(updateID, idx);
				} else {
					// something is not right
					log.fatal("no CmgmtAction match found!");
					Controller.getInstance().doQuitCMD(true);
				}
				// log.warn("CmgmtScheduler: currentRow: " + currentRow +
				// " permVal: " + permVal + " id: " + id + " update: " +
				// updateID + " action: " +
				// action);

				TableFieldUpdateTripple[] tfuTripples = cloneTableFieldUpdateTripple(action
						.getTableFieldUpdateTripple());
				final CustomerMgmtWorkunit wu = new CustomerMgmtWorkunit(
						action, tfuTripples, rowsThisUpdate, idx, tableID,
						updateID, currentRow, currentRow);

				enqueueUpdate(wu);
				// workunitQueue.put(wu);
			}

			if (newPos + addAccPos != offest_newCustAndAccount) {
				log.fatal("New Accounts or Customers are missing. UpdateID: "
						+ updateID + " newPos:" + newPos + " + addAccPos:"
						+ addAccPos + " == " + (newPos + addAccPos)
						+ " != offest_newCustAndAccount: "
						+ offest_newCustAndAccount);
				Controller.getInstance().doQuitCMD(true);
			}

			// // last workunit for internal signaling
			//
			// // prepare a pause WU for each worker
			// for (int i = 0; i < workerCount; i++) {
			// final WorkUnit wu = new WorkUnit(tableID, updateID, -1L,
			// -1L);
			// // wu.finished = false;
			// wu.pause = true;
			// workunitQueue.put(wu);
			// if (DEBUG) {
			// log.trace(" ProducerThread produce Workunit: "
			// + wu.toString());
			// }
			// }
			finishUpdate();
			finished.set(true);
			metascheduler.schedulerFinishedSignal();
		}

		protected void enqueueUpdate(CustomerMgmtWorkunit u) {
			// u.setUpdateBlackBox(parrentUpBB);
			updates[updatesCache_pos++] = u;

			// if updates batch is full, flush to producer/consumer queue
			if (updatesCache_pos == workUnitSize) {
				try {
					queue.put(new CustomerMgmtWorkunit(sortingID++, updates));
				} catch (InterruptedException e) {
					log.fatal(e);
				}
				// new updates batch
				updates = new CustomerMgmtWorkunit[workUnitSize];
				updatesCache_pos = 0;
			}
		}

		protected void finishUpdate() {
			if (updatesCache_pos > 0) {
				CustomerMgmtWorkunit[] lastUpdates = new CustomerMgmtWorkunit[updatesCache_pos];

				System.arraycopy(updates, 0, lastUpdates, 0, updatesCache_pos);

				try {
					queue.put(new CustomerMgmtWorkunit(sortingID++, lastUpdates));
				} catch (InterruptedException e) {
				}
			}

			// Indicate queue end, a poisonPill for each worker
			Update[] poisonPill = new Update[] { new Update(true) };
			try {
				for (int i = 0; i < workerCount; i++) {
					WorkUnit wu = new WorkUnit(sortingID++, poisonPill);
					wu.pause = true;
					queue.put(wu);
				}
			} catch (InterruptedException e) {

			}
			updates = new CustomerMgmtWorkunit[workUnitSize];
			updatesCache_pos = 0;
		}

		// protected void enqueueUpdate(Update u) {
		// // u.setUpdateBlackBox(parrentUpBB);
		// updates[pos++] = u;
		//
		// // if updates batch is full, flush to producer/consumer queue
		// if (pos == workUnitSize) {
		// try {
		//
		// // CORRECTNESS VERIFICATION CODE
		// queue.put(updates);
		// } catch (InterruptedException e) {
		// log.fatal(e);
		// }
		// //new updates batch
		// updates = new Update[workUnitSize];
		// pos = 0;
		// }
		// }
		//
		// protected void finishUpdate() {
		// if (pos > 0) {
		// Update[] lastUpdates = new Update[pos];
		//
		// System.arraycopy(updates, 0, lastUpdates, 0, pos);
		// try {
		// queue.put(lastUpdates);
		// } catch (InterruptedException e) {
		// }
		// }
		//
		// // Indicate queue end, a poisonPill for each worker
		// Update[] poisonPill = new Update[] { new Update(true) };
		// try {
		// for (int i = 0; i < workerCount; i++) {
		// queue.put(poisonPill);
		// }
		// } catch (InterruptedException e) {
		//
		// }
		// updates = new Update[workUnitSize];
		// pos = 0;
		// }

		// /**
		// *
		// * @param workerID
		// * [0, workerCount]
		// * @param wu
		// */
		// private void setRangesPerWorker(int workerID, WorkUnit wu) {
		// WorkUnit schedWU = getCurrentSchedulerWU();
		// int partitionNumber = workerID + 1;
		// long rowStart = getCurrentSchedulerWU().rowStart
		// - 1
		// + StaticHelper.getPartitionStart(
		// getCurrentSchedulerWU().rowCountOfWorkunit,
		// workerCount, partitionNumber);
		//
		// // do the same for stop.
		// long rowStop = getCurrentSchedulerWU().rowStart
		// - 1
		// + StaticHelper.getPartitionStop(
		// getCurrentSchedulerWU().rowCountOfWorkunit,
		// workerCount, partitionNumber);
		// long rowCountOfWorkunit = rowStop - rowStart + 1;
		//
		// wu.set(schedWU.tableID, null, rowStart, rowStop,
		// rowCountOfWorkunit, schedWU.updateID);
		// }
	}

	// private class ColumnOrderingNodeParser extends Parser<Generator> {
	//
	// public ColumnOrderingNodeParser(boolean required, boolean used,
	// Generator parent) throws ConfigurationException {
	// super(required, used, NODE_PARSER_columnOrdering, parent,
	// NODE_PARSER_columnOrdering_desc);
	// }
	//
	// @Override
	// protected void parse(Node node) throws XmlException {
	//
	// ArrayList<TableFieldUpdateTripple> tmpfields = new
	// ArrayList<TableFieldUpdateTripple>();
	// String text;
	//
	// if (node == null || (text = node.getTextContent()) == null) {
	// if (this.isRequired()) {
	// error(node, " must not be empty.");
	// }
	// } else {
	// // try {
	// // fields = parseColumnLayout(text);
	// // } catch (ConfigurationException e) {
	// // error(node, e.getMessage());
	// // }
	// }
	// }
	// }

	public class TableFieldUpdateTripple {
		public int tableID;
		public int fieldID;
		public Update update;

		public TableFieldUpdateTripple(TableFieldUpdateTripple sourceForClone) {
			this.tableID = sourceForClone.tableID;
			this.fieldID = sourceForClone.fieldID;
		}

		public TableFieldUpdateTripple(int tableID, int fieldID) {
			this.tableID = tableID;
			this.fieldID = fieldID;
		}
	}

	@Override
	public long getFirstSortingIDForPartition(Partition wu) {
		return 0;
	}
}
