/*******************************************************************************
 * Copyright (c) 2013, bankmark and/or its affiliates. All rights reserved. 
 * bankmark UG PROPRIETARY/CONFIDENTIAL. Use is subject to license terms.
 *
 *
 ******************************************************************************/
package tpc.di;

import java.util.concurrent.BlockingQueue;

import org.apache.log4j.Logger;

import pdgf.Controller;
import pdgf.common.jmx.SelfMonitoring;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.CDCUpdateProducer;
import pdgf.core.dataGenerator.UpdateBlackBox;
import pdgf.core.dataGenerator.beans.Update;
import pdgf.core.dataGenerator.beans.WorkUnit;
import pdgf.core.dbSchema.Project;
import pdgf.core.dbSchema.Table;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.util.Constants;
import pdgf.util.math.BijectivePermutation;
import pdgf.util.random.PdgfDefaultRandom;

/**
 * @author Michael Frank
 * @author Manuel Danisch
 * @version 0.2 beta Aug 30 2011
 * 
 */
public class MergeUpdateBlackBox extends UpdateBlackBox {
	private static final Logger log = Logger
			.getLogger(MergeUpdateBlackBox.class);

	private static final String FINWIRE_CMP_TABLE_NAME = "FINWIRE-cmp";
	private static final String FINWIRE_SEC_TABLE_NAME = "FINWIRE-sec";
	private static final String FINWIRE_FIN_TABLE_NAME = "FINWIRE-fin";

	private Project p;
	private Table table_finwireCMP, table_finwireSEC, table_finwireFIN;
	private UpdateBlackBox cmpUpdateBB, secUpdateBB, finUpdateBB;

	public MergeUpdateBlackBox() throws ConfigurationException {
		super();
	}

	public static enum TABLE {
		CMP, SEC, FIN;
	}

	@Override
	public boolean initialize(Table t) throws ConfigurationException,
			XmlException {

		this.p = t.getParent();
		this.table_finwireCMP = p.getTable(FINWIRE_CMP_TABLE_NAME);
		this.table_finwireSEC = p.getTable(FINWIRE_SEC_TABLE_NAME);
		this.table_finwireFIN = p.getTable(FINWIRE_FIN_TABLE_NAME);
		this.cmpUpdateBB = table_finwireCMP.getUpdateBlackBox();
		this.secUpdateBB = table_finwireSEC.getUpdateBlackBox();
		this.finUpdateBB = table_finwireFIN.getUpdateBlackBox();
		super.initialize(t);
		return true;
	}

	@Override
	public long getRowsInUpdate(int updateID) {
		if (updateID < 0) {
			throw new IllegalArgumentException("Illegal updateID '" + updateID
					+ "'. Allowed range [0, " + Integer.MAX_VALUE + "]");
		} else if (updateID == 0) {
			return cmpUpdateBB.getRowsInUpdate(updateID);
		} else {
			int offsetUpdateID = updateID - 1;
			return cmpUpdateBB.getRowsInUpdate(updateID)
					+ secUpdateBB.getRowsInUpdate(offsetUpdateID)
					+ finUpdateBB.getRowsInUpdate(offsetUpdateID);
		}
	}

	@Override
	public long getMaxRowID(int updateID) throws IllegalArgumentException {
		if (updateID < 0) {
			return super.getMaxRowID(updateID);
		} else if (updateID == 0) {
			return cmpUpdateBB.getMaxRowID(updateID);
		} else {
			int offsetUpdateID = updateID - 1;
			return cmpUpdateBB.getMaxRowID(updateID)
					+ secUpdateBB.getMaxRowID(offsetUpdateID)
					+ finUpdateBB.getMaxRowID(offsetUpdateID);
		}
	}

	@Override
	public CDCUpdateProducer newCDCUpdateProducerInstance(int updateID,
			BlockingQueue<WorkUnit> updatesQueue, int workUnitSize,
			int workerCount) {

		return new MergeUpdateProducer(this, updateID, updatesQueue,
				workUnitSize, workerCount);
	}

	protected class MergeUpdateProducer extends CDCUpdateProducer {
		// private final int offsetUpID; // is updateID - 1 for sec and fin
		// entries
		// private UpdateBlackBox cmpUpdateBB, secUpdateBB, finUpdateBB;
		// private AbstractPDGFRandom rng;

		private long rowsInUpdate;

		public MergeUpdateProducer(UpdateBlackBox parrent, int updateID,
				BlockingQueue<WorkUnit> q, int workUnitSize, int workers) {
			super(parrent, updateID, q, workUnitSize, workers);
			this.setName("MergeUpdateBlackBox:MergeUpdateProducer");

		}

		@Override
		public long getGeneratedRows() {
			return getRowsInUpdate(updateID);
		}

		@Override
		public RowIDProvider getRowIdMappigProvider() {
			return null;
		}

		@Override
		public void run() {
			// cache some stuff for later use
			final int upID = this.updateID;
			final int offsetUpID = updateID - 1;
			final BijectivePermutation updateLinesPerm_SEC;
			final BijectivePermutation updateLinesPerm_FIN;
			final BijectivePermutation updateLinesPerm_CMP;
			final UpdateBlackBox updateBB_CMP = table_finwireCMP
					.getUpdateBlackBox();
			final UpdateBlackBox updateBB_SEC = table_finwireSEC
					.getUpdateBlackBox();
			final UpdateBlackBox updateBB_FIN = table_finwireFIN
					.getUpdateBlackBox();
			final long maxRowIDLastUpdate_AllTables = upID > 0 ? getMaxRowID(upID - 1)
					: -1;
			final long rowsInUpdate_CMP = updateBB_CMP.getRowsInUpdate(upID);

			// seed cmp rng
			final AbstractPDGFRandom rng = new PdgfDefaultRandom(p
					.getSeedingStrategy().getTableSeed(
							table_finwireCMP.getTableID()));
			long seed = rng.nextLong(upID);
			rng.setSeed(seed);
			// System.out.println("tableSeed: "
			// + p.getSeedingStrategy().getTableSeed(
			// finwireCMP.getTableID()) + " updateSeed: " + seed);

			// special case: historical part, only CMP entry's are generated
			if (upID == 0) {
				updateLinesPerm_CMP = updateBB_CMP
						.getUpdateLinesPermutation(upID);
				// CMP consists only of new updates
				for (long currentRowAndID = 0; currentRowAndID < rowsInUpdate_CMP; currentRowAndID++) {
					generateUpdateInSubtable(upID, table_finwireCMP,
							updateLinesPerm_CMP, currentRowAndID,
							currentRowAndID, rowsInUpdate_CMP,
							maxRowIDLastUpdate_AllTables);
				}
			} else {

				long currentRow_CMP = 0, currentRow_SEC = 0, currentRow_FIN = 0;

				final long rowsInUpdate_SEC = updateBB_SEC
						.getRowsInUpdate(offsetUpID);
				final long rowsInUpdate_FIN = updateBB_FIN
						.getRowsInUpdate(offsetUpID);
				final long rowsInUpdate_AllTables = getRowsInUpdate(upID);

				if (Constants.VALIDATE_MODE && Constants.VALIDATE_MODE_VERBOSE) {
					log.warn("VALIDATION_MODE info :"
							+ this.getClass().getName()
							+ " Going to generate updateID: " + upID
							+ " totalRows:" + rowsInUpdate_AllTables
							+ " rows_SEC:" + rowsInUpdate_SEC + " rows_CMP:"
							+ rowsInUpdate_CMP + " rows_FIN:"
							+ rowsInUpdate_FIN + " existingCMPIDs: "
							+ cmpUpdateBB.getExistingIDsCount(upID)
							+ " maxValidCmpID: " + cmpUpdateBB.getMaxID(upID));
				}
				updateLinesPerm_SEC = updateBB_SEC
						.getUpdateLinesPermutation(offsetUpID);
				updateLinesPerm_FIN = updateBB_FIN
						.getUpdateLinesPermutation(offsetUpID);
				updateLinesPerm_CMP = updateBB_CMP
						.getUpdateLinesPermutation(upID);

				// first generate all FIN entry's for the current update. After
				// that, randomly generate CMP and SEC entry's. For the case
				// that either the CMP or SEC entry's are depleted, we no longer
				// need to choose randomly.

				for (long currentRow_AllTables = 0; currentRow_AllTables < rowsInUpdate_AllTables; currentRow_AllTables++) {

					// generate FIN rows
					if (currentRow_FIN < rowsInUpdate_FIN) {
						generateUpdateInSubtable(offsetUpID, table_finwireFIN,
								updateLinesPerm_FIN, currentRow_FIN,
								currentRow_AllTables, rowsInUpdate_AllTables,
								maxRowIDLastUpdate_AllTables);
						currentRow_FIN++;

					} else {
						// randomly generate either a CMP or a SEC entry.
						// ElseIfs are for the case that either the CMP or SEC
						// entry's are depleted and we no longer need to choose
						// randomly.
						if (currentRow_CMP < rowsInUpdate_CMP
								&& currentRow_SEC < rowsInUpdate_SEC) {
							long remainingCMPRows = rowsInUpdate_CMP
									- currentRow_CMP;
							long remainingSECRows = rowsInUpdate_SEC
									- currentRow_SEC;

							// determining the next entry type (cmp or sec)
							long scaledRandom = (long) Math.floor(rng
									.nextDouble()
									* (remainingCMPRows + remainingSECRows));
							if (scaledRandom < remainingCMPRows) {
								// generate a CMP entry
								generateUpdateInSubtable(upID,
										table_finwireCMP, updateLinesPerm_CMP,
										currentRow_CMP, currentRow_AllTables,
										rowsInUpdate_AllTables,
										maxRowIDLastUpdate_AllTables);
								currentRow_CMP++;
							} else {
								// generate a SEC entry
								generateUpdateInSubtable(offsetUpID,
										table_finwireSEC, updateLinesPerm_SEC,
										currentRow_SEC, currentRow_AllTables,
										rowsInUpdate_AllTables,
										maxRowIDLastUpdate_AllTables);
								currentRow_SEC++;
							}
						} else if (currentRow_CMP < rowsInUpdate_CMP) {
							// generate a cmp entry
							generateUpdateInSubtable(upID, table_finwireCMP,
									updateLinesPerm_CMP, currentRow_CMP,
									currentRow_AllTables,
									rowsInUpdate_AllTables,
									maxRowIDLastUpdate_AllTables);
							currentRow_CMP++;
						} else if (currentRow_SEC < rowsInUpdate_SEC) {
							// generate a sec entry
							generateUpdateInSubtable(offsetUpID,
									table_finwireSEC, updateLinesPerm_SEC,
									currentRow_SEC, currentRow_AllTables,
									rowsInUpdate_AllTables,
									maxRowIDLastUpdate_AllTables);
							currentRow_SEC++;
						} else {
							log.fatal("Something's gone wrong. No lines left.");
							Controller.getInstance().doQuitCMD(true);
						}
					}
				}
				if (currentRow_CMP != rowsInUpdate_CMP) {
					log.fatal("Number of generated CMP rows '" + currentRow_CMP
							+ "' does not match expected CMP rows: "
							+ rowsInUpdate_CMP);
					Controller.getInstance().doQuitCMD(true);
				}
				if (currentRow_FIN != rowsInUpdate_FIN) {
					log.fatal("Number of generated FIN rows '" + currentRow_FIN
							+ "' does not match expected FIN rows: "
							+ rowsInUpdate_FIN);
					Controller.getInstance().doQuitCMD(true);
				}
				if (currentRow_SEC != rowsInUpdate_SEC) {
					log.fatal("Number of generated SEC rows '" + currentRow_SEC
							+ "' does not match expected SEC rows: "
							+ rowsInUpdate_SEC);
					Controller.getInstance().doQuitCMD(true);
				}

			}
			finishUpdate();
			finished.set(true);

			if (Constants.SELF_MONITORING_ENABLED) {
				String key = this.getClass().getName() + '#'
						+ getTable().getName();
				SelfMonitoring.instance().storeThreadInfo(key);
			}
		}

		private void generateUpdateInSubtable(final int updateID,
				final Table currentSubTable,
				final BijectivePermutation updateLinesPermutation,
				final long subTableRow, final long currentRow_AllTables,
				final long rowsThisUpdate_AllTables,
				final long maxRowIDLastUpdate_AllTables) {

			long id;// the default id.
			long actionID_IDX;// the index 'idx' as in getNewID(updateID, idx)
								// or getChangedID(updateID, idx);

			final UpdateBlackBox upBB_currentSubTable = currentSubTable
					.getUpdateBlackBox();
			final Update tmpUp;

			// Historical part
			if (updateID == 0) {
				id = subTableRow; // Historical part: as only ACTION_NEW ->
									// row==id
				tmpUp = upBB_currentSubTable.getNewUpdateObject(id,
						ACTION.ACTION_NEW, updateID, currentRow_AllTables,
						rowsThisUpdate_AllTables, maxRowIDLastUpdate_AllTables,
						currentSubTable.getTableID());
			} else if (currentSubTable == table_finwireFIN) {
				// log.warn(this.getClass().getSimpleName()
				// + " FinSubTable updateID: " + updateID
				// + " subTableRow==actionID_IDX: " + subTableRow);

				// FINWIRE-fin only consists of new entries
				actionID_IDX = subTableRow; // =id;
				tmpUp = upBB_currentSubTable.getNewUpdateObject(
						ACTION.ACTION_NEW, updateID, currentRow_AllTables,
						rowsThisUpdate_AllTables, maxRowIDLastUpdate_AllTables,
						currentSubTable.getTableID(), actionID_IDX);

				// old way. custom initializer chooses a random existing id
				// tmpUp.setUpdateInitializer(FinwireFinUpdateInitializer.finwireFinUpdateInitializer);
			} else {
				long newIDsThisUpdate = upBB_currentSubTable
						.getNewIDsCountInUpdate(updateID);
				long changeIDsThisUpdate = upBB_currentSubTable
						.getChangedIDsCountInUpdate(updateID);
				long changedOffset = newIDsThisUpdate + changeIDsThisUpdate;
				long permVal = updateLinesPermutation
						.getPermutation(subTableRow);

				ACTION action;
				if (permVal < newIDsThisUpdate) {
					// id = upBB.getNewID(updateID, permVal);
					actionID_IDX = permVal;
					action = ACTION.ACTION_NEW;
					if (Constants.VALIDATE_MODE) {
						if (actionID_IDX >= upBB_currentSubTable
								.getNewIDsCountInUpdate(updateID)) {
							throw new IllegalArgumentException(
									"VALIDATION_MODE FATAL ERROR : Index verification error!"
											+ " can not procced. The requested newID index '"
											+ actionID_IDX
											+ "' does not exist  in this updateID '"
											+ updateID
											+ "'. Allowed range: [0, "
											+ (getNewIDsCountInUpdate(updateID) - 1)
											+ "]+\n" + upBB_currentSubTable);
						}
					}

				} else if (permVal >= newIDsThisUpdate
						&& permVal < changedOffset) {
					// id = upBB.getChangedID(updateID, permVal - newOffset);
					actionID_IDX = permVal - newIDsThisUpdate;
					action = ACTION.ACTION_CHANGE;
					if (Constants.VALIDATE_MODE) {
						if (actionID_IDX >= upBB_currentSubTable
								.getChangedIDsCountInUpdate(updateID)) {
							throw new IllegalArgumentException(
									"VALIDATION_MODE FATAL ERROR : Index verification error!"
											+ " can not procced. The requested newID index '"
											+ actionID_IDX
											+ "' does not exist  in this updateID '"
											+ updateID
											+ "'. Allowed range: [0, "
											+ (getChangedIDsCountInUpdate(updateID) - 1)
											+ "]+\n" + upBB_currentSubTable);
						}
					}
				} else {
					// System.out.println("DELETE ACTION curRow: " + currentRow
					// + " PermVal: " + permVal + " newOffset: " + newOffset +
					// " changedOffset: " + changedOffset);
					// id = upBB.getDeletedID(updateID, permVal - newOffset);
					actionID_IDX = permVal - changedOffset;
					action = ACTION.ACTION_DELETE;
					if (Constants.VALIDATE_MODE) {
						if (actionID_IDX >= upBB_currentSubTable
								.getDeletedIDsCountInUpdate(updateID)) {
							throw new IllegalArgumentException(
									"VALIDATION_MODE FATAL ERROR : Index verification error!"
											+ " can not procced. The requested newID index '"
											+ actionID_IDX
											+ "' does not exist  in this updateID '"
											+ updateID
											+ "'. Allowed range: [0, "
											+ (getDeletedIDsCountInUpdate(updateID) - 1)
											+ "]+\n" + upBB_currentSubTable);
						}
					}
				}

				tmpUp = upBB_currentSubTable.getNewUpdateObject(action,
						updateID, currentRow_AllTables,
						rowsThisUpdate_AllTables, maxRowIDLastUpdate_AllTables,
						currentSubTable.getTableID(), actionID_IDX);

			}

			// DEBUG CODE
			// log.warn(tmpUp);

			// final Update tmpUp = upBB.getUpdate(action, id, updateID);
			// tmpUp.setInUpdateRowID(currentRow);
			// tmpUp.setRowsThisUpdate(rowsInUpdate);
			// tmpUp.setMaxIDLastUpdate(maxIDLastUpdate);
			// tmpUp.setMaxRowID(maxRowIDLastUpdate);
			// System.out.println(tmpUp);
			enqueueUpdate(tmpUp);

			// System.out.println("Table: " + table.getName() + ", updateID: "
			// + upID + ", currentRow: " + currentRow + ", currentID: "
			// + id + ", actiontype: " + action);

		}
	}

	// public static class FinwireFinUpdateInitializer implements
	// UpdateInitializer {
	//
	// public static final FinwireFinUpdateInitializer
	// finwireFinUpdateInitializer = new FinwireFinUpdateInitializer();
	//
	// @Override
	// public void initialize(Update u, UpdateBlackBox ubb) {
	// idx?
	// u.setID(ubb.getExistingID(u.getIDX(), u.getUpdateID()));
	//
	// u.setUpdateID(ubb.getNewInWhichUpdateID(u.getId()));
	// if (Constants.VALIDATE_MODE && Constants.VALIDATE_MODE_VERBOSE)
	// log.warn("VALIDATION_MODE info: FinwireFinUpdateInitializer: idx: "
	// + u.getIDX()
	// + " updateID: "
	// + u.getUpdateID()
	// + " -> id: " + u.getId());
	//
	// u.runDefaultInitializer(ubb);
	// }
	//
	// }
}
