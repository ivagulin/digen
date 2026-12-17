/*******************************************************************************
 * Copyright (c) 2013, bankmark and/or its affiliates. All rights reserved. 
 * bankmark UG PROPRIETARY/CONFIDENTIAL. Use is subject to license terms.
 *
 *
 ******************************************************************************/
package tpc.di;

import java.util.concurrent.BlockingQueue;

import pdgf.common.jmx.SelfMonitoring;
import pdgf.core.dataGenerator.CDCUpdateProducer;
import pdgf.core.dataGenerator.UpdateBlackBox;
import pdgf.core.dataGenerator.beans.Update;
import pdgf.core.dataGenerator.beans.WorkUnit;
import pdgf.core.dbSchema.Table;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.util.Constants;
import pdgf.util.math.BijectivePermutation;

/**
 * @author Michael Frank (michael.frank@bankmark.de) 
 * @version 1.0 11.11.2013
 */
public class TradeSourceUpdateBlackBox extends UpdateBlackBox {

	public TradeSourceUpdateBlackBox() throws ConfigurationException {
		super();
	}

	@Override
	public CDCUpdateProducer newCDCUpdateProducerInstance(int updateID,
			BlockingQueue<WorkUnit> updatesQueue, int workUnitSize,
			int workerCount) {

		return new TradeSourceUpdateProducer(this, updateID, updatesQueue,
				workUnitSize, workerCount);
	}

	public static class TradeSourceRowIDMappingProvider implements
			RowIDProvider {

		public static final TradeSourceRowIDMappingProvider INSTANCE = new TradeSourceRowIDMappingProvider();

		@Override
		public long getRowID(long id, int updateID, ACTION a, UpdateBlackBox ubb) {
			if (updateID == 0) {
				return id;
			}
			long delCount = ubb.getDeletedIDsCountInUpdate(updateID);
			// long newCount = ubb.getNewIDsCountInUpdate(updateID);
			// System.out.println("prev new ids: "+
			// ubb.getNewIDsCountInUpdate(updateID-1)+ " pref maxrowIDs: " +
			// ubb.getMaxRowID(updateID-1) +" curMaxrowIDs: " +
			// ubb.getMaxRowID(updateID) + " rowsInupdate: " +
			// ubb.getRowsInUpdate(updateID) );
			switch (a) {
			case ACTION_NEW:

				// index starts at 0. if lastID (getMaxID()) in update 1 was
				// 100, and current id is 101, the idx = 101-(100+1)=0
				long idx = id - (ubb.getMaxID(updateID - 1) + 1);

				// System.out.println("\nnewCount:" + newCount+ " delCount: " +
				// delCount + " id: " + id + " - maxID("+(updateID-1)+")=" +
				// ubb.getMaxID(updateID - 1)+" = idx " + idx);
				long row;
				if (idx * 2 < delCount * 2) {
					row = idx * 2;
				} else {
					row = delCount + idx;
				}
				if (Constants.VALIDATE_MODE) {
					validateRow_NEW(id, updateID, a, ubb, idx, row);
				}
				return row;

			case ACTION_DELETE:

				long permIDX = ubb.getDeletedPerm().getInversePermutation(id,
						updateID - 1).permutationResult;
				long row2 = permIDX * 2 + 1;
				if (Constants.VALIDATE_MODE) {
					validateRow_DEL(id, updateID, a, ubb, permIDX, row2);
				}
				return row2;

			default:
				throw new UnsupportedOperationException("Action: " + a
						+ " not supported");
			}
		}

		private void validateRow_DEL(long id, int updateID, ACTION a,
				UpdateBlackBox ubb, long permIDX, long row2) {
			if (id != ubb.getDeletedID(updateID, permIDX)) {
				System.out.println("id: " + id + " updateID: " + updateID
						+ " action: " + a + " del[" + permIDX + "]="
						+ ubb.getDeletedID(updateID, permIDX) + " ->row: "
						+ row2);

				System.out
						.println("ERROR! getRowForID ACTION_DELETE del idx is wrong");
			}
		}

		private void validateRow_NEW(long id, int updateID, ACTION a,
				UpdateBlackBox ubb, long idx, long row) {
			if (id != ubb.getNewID(updateID, idx)) {
				System.out.println("__id: " + id + " updateID: " + updateID
						+ " action: " + a + " getMaxID(" + (updateID - 1)
						+ ")=" + ubb.getMaxID(updateID - 1) + " new[" + idx
						+ "]==" + ubb.getNewID(updateID, idx) + " ->row: "
						+ row);

				System.out
						.println("ERROR! getRowForID ACTION_NEW new idx is wrong");
			}
		}

	}

	protected static class TradeSourceUpdateProducer extends CDCUpdateProducer {

		public TradeSourceUpdateProducer(UpdateBlackBox ubb, int updateID,
				BlockingQueue<WorkUnit> q, int suggestMaxWorkunitSize,
				int workers) {
			super(ubb, updateID, q, suggestMaxWorkunitSize, workers);
		}

		public RowIDProvider getRowIdMappigProvider() {
			return TradeSourceRowIDMappingProvider.INSTANCE;
		}

		@Override
		public void run() {
			currentSortingID = 0;

			final UpdateBlackBox ubb = this.ubb;
			final Table table = ubb.getTable();
			final int table_ID = table.getTableID();
			final int updateID = this.updateID;

			// long timesOld = 0, timesSpecial = 0, timesOld2 = 0, timesNew =
			// 0,timesNew2 = 0, start;

			// first "historical" update
			final long maxIDLastUpdate = updateID > 0 ? ubb
					.getMaxID(updateID - 1) : -1;
			final long maxRowIDLastUpdate = updateID > 0 ? ubb
					.getMaxRowID(updateID - 1) : -1;
			if (updateID == 0) {
				long historicalSize = ubb.getRowsInUpdate(updateID);
				if (Constants.VALIDATE_MODE && Constants.VALIDATE_MODE_VERBOSE)
					log.warn("VALIDATION_MODE info: updateID:" + updateID
							+ " rowsInUpdate:" + historicalSize
							+ " maxIDLastUpdate:" + 0 + " tableID:" + table_ID
							+ " newIDsThisUpdate:" + historicalSize);

				// FIXME! ANYONE NODE PARALELLITY FEATURE: parallelization point
				// for
				// spliting workload by rows
				generateOnlyNewUpdates(ubb, updateID, maxIDLastUpdate, -1,
						historicalSize, table_ID);

			} else {
				ACTION action = null;

				final long rowsInUpdate = ubb.getRowsInUpdate(updateID);
				// final long[] newIDs = getNewIDs(updateID);

				final long newIDsThisUpdate = ubb
						.getNewIDsCountInUpdate(updateID);

				// special case: all actions are new
				if (table.getNewPercentage() == 100d) {
					if (Constants.VALIDATE_MODE
							&& Constants.VALIDATE_MODE_VERBOSE) {
						log.warn("VALIDATION_MODE info: updateID:" + updateID
								+ " rowsInUpdate:" + rowsInUpdate
								+ " maxIDLastUpdate:" + maxIDLastUpdate
								+ " tableID:" + table_ID + " newIDsThisUpdate:"
								+ newIDsThisUpdate);
					}

					// FIXME! ANYONE NODE PARALELLITY FEATURE: parallelization
					// point
					// for spliting workload by rows
					generateOnlyNewUpdates(ubb, updateID, maxIDLastUpdate,
							maxRowIDLastUpdate, rowsInUpdate, table_ID);

				} else {
					final long delIDsThisUpdate = ubb
							.getDeletedIDsCountInUpdate(updateID);

					BijectivePermutation perm = ubb
							.getUpdateLinesPermutation(updateID);

					long mixingRowOffset = delIDsThisUpdate * 2;
					long getActionIDIDX;

					// FIXME! ANYONE NODE PARALELLITY FEATURE: parallelization
					// point
					// for spliting workload by rows
					long tmpID;
					for (long currentRow = 0; currentRow < rowsInUpdate; currentRow++) {
						// permVal = perm.getPermutation(currentRow);
						// System.out.print(i + " rand: " + rand);

						if (currentRow < mixingRowOffset) {
							// mix arrays
							// currentRow &1 == currentRow mod 2, jit wont
							// optimize this
							if ((currentRow & 1L) == 0) {
								action = ACTION.ACTION_NEW;
								int newIDX = (int) (currentRow / 2);
								getActionIDIDX = newIDX;
								if (newIDX > ubb
										.getNewIDsCountInUpdate(updateID)) {
									throw new RuntimeException(
											"newIDX '"
													+ newIDX
													+ "'out of bounds [0,"
													+ ubb.getNewIDsCountInUpdate(updateID)
													+ "]");
								}
								tmpID = ubb.getNewID(updateID, newIDX);
								// System.out.println("TSUP: row: " + currentRow
								// + "  uid:" + updateID + " new["
								// + newIDX + "]=" + tmpID);
							} else {
								action = ACTION.ACTION_DELETE;
								int delIDX = (int) ((currentRow - 1) / 2);
								getActionIDIDX = delIDX;
								if (delIDX > ubb
										.getDeletedIDsCountInUpdate(updateID)) {
									throw new RuntimeException(
											"delIDX '"
													+ delIDX
													+ "'out of bounds [0,"
													+ ubb.getDeletedIDsCountInUpdate(updateID)
													+ "]");
								}
								tmpID = ubb.getDeletedID(updateID, delIDX);
								// System.out.println("TSUP: row: " + currentRow
								// + "  uid:" + updateID + " del["
								// + delIDX + "]=" + tmpID);
							}

						} else {
							action = ACTION.ACTION_NEW;
							// only bigger array left
							int newIDX = (int) (currentRow - delIDsThisUpdate);
							if (newIDX > ubb.getNewIDsCountInUpdate(updateID)) {
								throw new RuntimeException("newIDX '" + newIDX
										+ "'out of bounds [0,"
										+ ubb.getNewIDsCountInUpdate(updateID)
										+ "]");
							}
							getActionIDIDX = newIDX;
							tmpID = ubb.getNewID(updateID, newIDX);
							// System.out.println("TSUP: row: " + currentRow
							// + "  uid:" + updateID + " new[" + newIDX
							// + "]=" + tmpID);
						}

						final Update tmpUp = ubb.getNewUpdateObject(action,
								updateID, currentRow, rowsInUpdate,
								maxRowIDLastUpdate, table_ID, getActionIDIDX);
						// tmpUp.initialize(ubb);

						if (Constants.VALIDATE_MODE) {
							long rowID = TradeSourceRowIDMappingProvider.INSTANCE
									.getRowID(tmpID, updateID, action, ubb);
							if (rowID != currentRow) {
								throw new RuntimeException(
										"Implementation error in TradeSourceRowIDMappingProvider. This row: "
												+ currentRow
												+ " RowIDMappingProvider: "
												+ rowID + " " + tmpUp);
							}
						}
						enqueueUpdate(tmpUp);

					}
				}
			}

			finishUpdate();
			// localqueue.put(new Update(true));
			finished.set(true);

			if (Constants.SELF_MONITORING_ENABLED) {
				String key = this.getClass().getName() + '#' + table.getName();
				SelfMonitoring.instance().storeThreadInfo(key);
				key = this.getClass().getName() + "#ALL";
				SelfMonitoring.instance().storeThreadInfo(key);
			}
		}
	}
}
