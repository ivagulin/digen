/*******************************************************************************
 * Copyright (c) 2013, bankmark and/or its affiliates. All rights reserved. 
 * bankmark UG PROPRIETARY/CONFIDENTIAL. Use is subject to license terms.
 *
 *
 ******************************************************************************/
package tpc.di;

import pdgf.common.util.xml.XMLUtil;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.UpdateBlackBox;
import pdgf.core.dbSchema.Project;
import pdgf.core.dbSchema.Table;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.util.Constants;

/**
 * 
 * FINWIRE Fin updateBB runs over all active companys per update
 * 
 * finwireFin.getNewIdCount(updateID) == finwireFin.getRowsInUpdate(UpdateID) ==
 * finwire_cmp.getExistingIDCount(updateID);
 * 
 * @author Manuel Danisch
 * @author Michael Frank
 * @version 0.2 beta Aug 30 2011
 * 
 */
public class FinWireFinBlackBox extends UpdateBlackBox {

	private Project p;
	private Table table_FINWIRE_FIN;
	private Table table_FINWIRE_CMP;

	private UpdateBlackBox upBB_FIN_CMP;

	private long[] maxRowIDCache;
	private long[] rowsInUpdateCache;
	private long meanRowsPerUpdate;

	public FinWireFinBlackBox() throws ConfigurationException {
		super();
	}

	@Override
	public boolean initialize(Table t) throws ConfigurationException,
			XmlException {

		// get project and tables
		this.p = t.getProject();

		this.table_FINWIRE_CMP = p.getTable(TPC_DI_CONSTANTS.TABLE_FINWIRE_cmp);
		this.table_FINWIRE_FIN = p.getTable(TPC_DI_CONSTANTS.TABLE_FINWIRE_fin);

		if (t.getNewPercentage() != 100d || t.getChangedPercentage() != 0d
				|| t.getChangedPercentage() != 0d) {
			throw new ConfigurationException(
					"\nUPDATEBLACKBOX '"
							+ this.getClass().getName()
							+ "' init error at table: "
							+XMLUtil.getXmlNodePath(t.getXmlNode())
							+ ". This plugin does not support CHANGE or DELETE actions. <"
							+ Table.NODE_PARSER_newPercentage
							+ "> must be 100 and <"
							+ Table.NODE_PARSER_changedPercentage + ">,<"
							+ Table.NODE_PARSER_deletePercentage
							+ "> must be 0");
		}

		upBB_FIN_CMP = table_FINWIRE_CMP.getUpdateBlackBox();

		if (!upBB_FIN_CMP.isInitialized()) {
			getProject().initializeMeLater(
					this,
					"Custom Finwire Security BlackBox '"
							+ upBB_FIN_CMP.getClass().getSimpleName()
							+ "' not ready: " + upBB_FIN_CMP.getNodeInfo());
			return false; // initialize fail
		}

		// if (!finwireUpBB.isInitialized()) {
		// getProject().initializeMeLater(
		// this,
		// "Finwire Security BlackBox not ready: "
		// + finwireUpBB.getNodeInfo());
		// return false; // initialize fail
		// }


		// ####################################################################
		// Precalculate getRowsInUpdate() and getMaxRowID() values, as they are
		// very expensive.
		// ####################################################################
		if (t.getProject().isClone()) {
			Table rootsTable = t.getProject().getCloneSource()
					.getTable(t.getTableID());
			maxRowIDCache = ((FinWireFinBlackBox) rootsTable
					.getUpdateBlackBox()).maxRowIDCache;
			rowsInUpdateCache = ((FinWireFinBlackBox) rootsTable
					.getUpdateBlackBox()).rowsInUpdateCache;

		} else {
			this.lastUpdateID = t.getUpdateLastID();

			log.info(this.getClass().getSimpleName()
					+ ".initialize() LAST UPDATE ID: " + lastUpdateID);
			long[] maxRowIDCache = new long[lastUpdateID + 1];
			long[] rowsInUpdateCache = new long[lastUpdateID + 1];

			rowsInUpdateCache[0] = upBB_FIN_CMP.getRowsInUpdate(0);
			maxRowIDCache[0] = rowsInUpdateCache[0];

			for (int i = 1; i <= lastUpdateID; i++) {
				// this.getRowsInUpdate(UpdateID) ==
				// finwire_cmp.getExistingIDCount(updateID);
				rowsInUpdateCache[i] = calcRowsInUpdate(i);
				// maxRowID is over ALL updates! so it grows in very generation
				// by: rowsInUpdateCache[generation]
				maxRowIDCache[i] = maxRowIDCache[i - 1] + rowsInUpdateCache[i];
			}

			this.rowsInUpdateCache = rowsInUpdateCache;
			this.maxRowIDCache = maxRowIDCache;

		}
		// as rowID's start at 0, the number of total rowids is:
		// maxRowIDCache[maxRowIDCache.length - 1]+1
		meanRowsPerUpdate = (maxRowIDCache[maxRowIDCache.length - 1] - 1)
				/ maxRowIDCache.length;

		// historicalRowsPerUpdate = rowsInUpdateCache[0];
		if (Constants.VALIDATE_MODE && Constants.VALIDATE_MODE_VERBOSE) {
			log.warn("VALIDATION_MODE info: " + this.getClass().getSimpleName()
					+ ".initialize() meanRowsPerUpdate " + meanRowsPerUpdate);
			for (int i = 0; i <= lastUpdateID; i++) {

				log.warn("VALIDATION_MODE info: "
						+ this.getClass().getSimpleName()
						+ ".initialize() "
						+ i
						+ ": maxRowIDCache[i]:"
						+ maxRowIDCache[i]
						+ (i > 0 ? " Diference: "
								+ (maxRowIDCache[i] - maxRowIDCache[i - 1])
								: "")
						+ " rowsInUpdateCache[i]:"
						+ rowsInUpdateCache[i]
						+ " Difference: "
						+ (i > 0 ? +(rowsInUpdateCache[i] - rowsInUpdateCache[i - 1])
								: "") + " getNewInWhichUpdateID("
						+ maxRowIDCache[i] + ") "
						+ getNewInWhichUpdateID(maxRowIDCache[i]) + "== " + i
						+ " updateID -> "
						+ (getNewInWhichUpdateID(maxRowIDCache[i]) == i));
			}
		}

		if (table_FINWIRE_FIN.getNewPercentage() != 100d) {
			throw new ConfigurationException(
					"\nFinWireFinBlackBox init error at table: "
							+XMLUtil.getXmlNodePath(table_FINWIRE_FIN
									.getXmlNode()) + "\nnew percentage of "
							+ TPC_DI_CONSTANTS.TABLE_FINWIRE_fin
							+ " must be 100%\nDebug information:\n"
							+ this.toString());
		}

		super.initialize(t);
		if (t.getProject().isClone()) {
			log.debug(this.getClass() + " isClone?: "
					+ t.getProject().isClone()
					+ " Successfully initialized. LAST UPDATE ID: "
					+ getLastUpdateID());
		}
		return true;
	}

	@Override
	public long getRowsInUpdate(int updateID) {
		assert updateID >= 0 : " UpdateID was < 0 " + updateID;
		if (updateID < 0) {
			throw new IllegalArgumentException("Illegal updateID '" + updateID
					+ "'. Allowed range [0, " + Integer.MAX_VALUE + "]");
		}
		return rowsInUpdateCache[updateID];
	}

	private long calcRowsInUpdate(int updateID) {
		assert updateID >= 0 : " UpdateID was < 0 " + updateID;
		if (updateID < 0) {
			throw new IllegalArgumentException("Illegal updateID '" + updateID
					+ "'. Allowed range [0, " + Integer.MAX_VALUE + "]");

		}

		long rowsInUpdate = upBB_FIN_CMP.getExistingIDsCount(updateID);
		// System.out.println(upBB_FIN_CMP+ "\n UpdateID: " + updateID
		// + " upBB_FIN_CMP.getExistingIDsCount(updateID): "
		// + rowsInUpdate);
		return rowsInUpdate;
	}

	@Override
	public long getMaxRowID(int updateID) throws IllegalArgumentException {

		return maxRowIDCache[updateID];
	}

	@Override
	public long getMaxID(int updateID) {

		// ID==maxRowID as we only have ACTION_NEW
		return maxRowIDCache[updateID];
	}

	@Override
	public int getNewInWhichUpdateID(long id) {

		int gen = getNewInWhichUpdateID_(id, meanRowsPerUpdate, maxRowIDCache);

		// test new algorithm
		// int gen2 = getNewInWhichUpdateID_2(id);
		// if (gen != gen2) {
		// StringBuilder sb = new StringBuilder();
		// sb.append("this NEW IDS ranges: [");
		// for (int i = 0; i < lastUpdateID; i++) {
		// sb.append(getMaxID(i)).append(", ");
		//
		// }
		//
		// sb.append("]\n upBB_FIN_CMP NEW IDS ranges: [");
		// for (int i = 0; i < lastUpdateID; i++) {
		// sb.append(upBB_FIN_CMP.getMaxID(i)).append(", ");
		//
		// }
		//
		// sb.append("]\n upBB_FIN_CMP getExistingIDSCount [");
		// for (int i = 0; i < upBB_FIN_CMP.getLastUpdateID(); i++) {
		// sb.append(upBB_FIN_CMP.getExistingIDsCount(i)).append(", ");
		//
		// }
		//
		// for (int upID = 0; upID < 5; upID++) {
		// sb.append("]\n upBB_FIN_CMP getExistingIDS(").append(upID)
		// .append(") ");
		// long[] ids = new long[(int) upBB_FIN_CMP
		// .getExistingIDsCount(upID)];
		//
		// for (int idx = 0; idx < ids.length; idx++) {
		// ids[idx] = (upBB_FIN_CMP.getExistingID_unchecked(idx, upID));
		// }
		// Arrays.sort(ids);
		// sb.append(ids.length).append("#").append(Arrays.toString(ids));
		// sb.append("\n\t Deleted [");
		// for (int idx = 0; idx <
		// upBB_FIN_CMP.getDeletedIDsCountInUpdate(upID); idx++) {
		// sb.append(upBB_FIN_CMP.getDeletedID(upID, idx)).append(",");
		// }
		// sb.append("] getMaxID(").append(upID).append(")").append(upBB_FIN_CMP.getMaxID(upID)).append("\n");
		// }
		//
		// throw new IllegalArgumentException("METHOD MISMATCH id: " + id
		// + " getNewInWhichUpdateID_ " + gen
		// + "  getNewInWhichUpdateID_2 " + gen2 + " hist:"
		// + upBB_FIN_CMP.getNewIDsCountInUpdate(0) + " newIDS: "
		// + upBB_FIN_CMP.getNewIDsCountInUpdate(1) + " delIDS: "
		// + upBB_FIN_CMP.getDeletedIDsCountInUpdate(1) + "\n "
		// + upBB_FIN_CMP + "\n " + Arrays.toString(maxRowIDCache)
		// + "\n" + sb.toString());
		// }

		return gen;
	}

	private int getNewInWhichUpdateID_2(long id) {

		// substract historical size and check this special case
		if ((id -= upBB_FIN_CMP.getNewIDsCountInUpdate(0)) <= 0) {
			return 0;
		}

		long cmp_newPerUpdate = upBB_FIN_CMP.getNewIDsCountInUpdate(1);// gen
																		// 1-n
																		// same
																		// result
		long cmp_deletedPerUpdate = upBB_FIN_CMP.getDeletedIDsCountInUpdate(1);// gen
																				// 1-n
																				// same
																				// result

		int gen = (int) ((id + 1) / (cmp_newPerUpdate - cmp_deletedPerUpdate)) + 1;
		return gen;
	}

	private static final boolean DEBUG_SERCH_ALGO = false;

	private static int getNewInWhichUpdateID_(long id, long meanRowsPerUpdate,
			long[] maxRowIDCache) {

		// example: 10 ID's per update at 3 updates. Id ranges: [0,9] [10,19]
		// [20,29], mean:10

		int startUpdateID = (int) ((id - 1) / meanRowsPerUpdate);
		if (startUpdateID >= maxRowIDCache.length) {
			startUpdateID = maxRowIDCache.length - 1;
		}
		if (DEBUG_SERCH_ALGO)
			System.out.println("DEBUG!"
					+ FinWireFinBlackBox.class.getSimpleName() + " id:" + id
					+ " mean:" + meanRowsPerUpdate + " StarterUpdateID: "
					+ startUpdateID);

		long upper = maxRowIDCache[startUpdateID];
		if (DEBUG_SERCH_ALGO)
			System.out.println("DEBUG!"
					+ FinWireFinBlackBox.class.getSimpleName()
					+ ".getNewInWhichUpdateID( " + id + " ) maxRowIDCache["
					+ startUpdateID + "]=" + maxRowIDCache[startUpdateID]
					+ " mean:" + meanRowsPerUpdate);

		if (upper == id) {
			return startUpdateID;
		} else if (upper < id) {
			// search upward
			do {
				upper = maxRowIDCache[++startUpdateID];
				if (DEBUG_SERCH_ALGO)
					System.out.println("DEBUG!"
							+ FinWireFinBlackBox.class.getSimpleName()
							+ ".getNewInWhichUpdateID( " + id
							+ " )Search up: currentUpper: " + upper);
			} while (upper < id);
			return startUpdateID;
		} else {
			long lower;
			do {
				if (startUpdateID == 0) {
					return 0;
				}
				lower = maxRowIDCache[--startUpdateID];
				if (DEBUG_SERCH_ALGO)
					System.out.println("DEBUG!"
							+ FinWireFinBlackBox.class.getSimpleName()
							+ ".getNewInWhichUpdateID( " + id
							+ " )Search down: next lower: " + lower);
			} while (lower >= id);
			return startUpdateID + 1;
		}

	}

	public static void main(String[] args) {
		int start = 10;
		int generations = 7;
		long[] maxRowIDCache = new long[generations];
		maxRowIDCache[0] = start;
		System.out.println("0 maxRowIDCache[i]: " + maxRowIDCache[0]);
		for (int i = 1; i < maxRowIDCache.length; i++) {
			start++;
			maxRowIDCache[i] = maxRowIDCache[i - 1] + start;
			System.out.println(i + " maxRowIDCache[i]: " + maxRowIDCache[i]);
		}

		long meanRowsPerUpdate = (maxRowIDCache[generations - 1] + 1)
				/ maxRowIDCache.length;
		long maxID = maxRowIDCache[generations - 1];
		System.out
				.println("\n MAXID: " + maxID + " mean: " + meanRowsPerUpdate);
		try {
			FinWireFinBlackBox ubb = new FinWireFinBlackBox();

			for (int id = 0; id <= maxRowIDCache[maxRowIDCache.length - 1]; id++) {
				System.out.println(id
						+ "->"
						+ ubb.getNewInWhichUpdateID_(id, meanRowsPerUpdate,
								maxRowIDCache));
			}
		} catch (ConfigurationException e) {
			e.printStackTrace();
		}

	}

	@Override
	public long getNewIDsCountInUpdate(int updateID) {
		assert updateID >= 0 : " UpdateID was < 0 " + updateID;
		return getRowsInUpdate(updateID);
	}

	@Override
	public long getChangedIDsCountInUpdate(int updateID) {
		assert updateID >= 0 : " UpdateID was < 0 " + updateID;
		return 0;
	}

	@Override
	public long getDeletedIDsCountInUpdate(int updateID) {
		assert updateID >= 0 : " UpdateID was < 0 " + updateID;
		return 0;
	}
}
