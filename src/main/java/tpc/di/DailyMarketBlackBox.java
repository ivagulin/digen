/*******************************************************************************
 * Copyright (c) 2013, bankmark and/or its affiliates. All rights reserved. 
 * bankmark UG PROPRIETARY/CONFIDENTIAL. Use is subject to license terms.
 *
 *
 ******************************************************************************/
package tpc.di;

import java.util.Calendar;

import pdgf.common.util.xml.XMLUtil;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.UpdateBlackBox;
import pdgf.core.dbSchema.Project;
import pdgf.core.dbSchema.Table;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.util.Constants;

/**
 * @author Manuel Danisch
 * @author Michael Frank
 * @version 0.2 beta Aug 30 2011
 * 
 */
public class DailyMarketBlackBox extends UpdateBlackBox {

	private Project p;
	// private Table table_DailyMarket;
	private Table table_FIN_SEC;

	private long dailymarketBeginDate;
	private long finwireSecBeginDate;
	private int lastUpdateID_fin_SEC;
	private UpdateBlackBox upBB_Finwire_SEC;

	private Calendar finwireCalendar;
	private Calendar dailymarketCurrentCalendar;
	private long[] maxRowIDCache;
	private long[] rowsInUpdateCache;
	private long meanRowsPerUpdate;
	public int[] finWireUpdateIDMapping;

	public DailyMarketBlackBox() throws ConfigurationException {
		super();
	}

	@Override
	public boolean initialize(Table dailyMarketTable)
			throws ConfigurationException, XmlException {
		// get project and tables

		this.p = dailyMarketTable.getProject();
		// this.table_DailyMarket = t;
		this.table_FIN_SEC = p.getTable(TPC_DI_CONSTANTS.TABLE_FINWIRE_sec);

		if (dailyMarketTable.getNewPercentage() != 100d
				|| dailyMarketTable.getChangedPercentage() != 0d
				|| dailyMarketTable.getChangedPercentage() != 0d) {
			throw new ConfigurationException(
					"\nUPDATEBLACKBOX '"
							+ this.getClass().getName()
							+ "' init error at table: "
							+XMLUtil.getXmlNodePath(dailyMarketTable
									.getXmlNode())
							+ ". This plugin does not support CHANGE or DELETE actions. <"
							+ Table.NODE_PARSER_newPercentage
							+ "> must be 100 and <"
							+ Table.NODE_PARSER_changedPercentage + ">,<"
							+ Table.NODE_PARSER_deletePercentage
							+ "> must be 0");
		}

		lastUpdateID_fin_SEC = table_FIN_SEC.getUpdateLastID();
		upBB_Finwire_SEC = table_FIN_SEC.getUpdateBlackBox();

		if (!upBB_Finwire_SEC.isInitialized()) {
			getProject().initializeMeLater(
					this,
					"Custom Finwire Security BlackBox '"
							+ upBB_Finwire_SEC.getClass().getSimpleName()
							+ "' not ready: " + upBB_Finwire_SEC.getNodeInfo());
			return false; // initialize fail
		}

		// get properties from config
		dailymarketBeginDate = (long) p.getXMLProperty("DMBeginDate");
		finwireSecBeginDate = (long) p.getXMLProperty("FW_SEC_beginDate");
		assert finwireSecBeginDate < dailymarketBeginDate : "FINWIRE-sec must start before DailyMarket";

		dailymarketCurrentCalendar = Calendar.getInstance();
		finwireCalendar = Calendar.getInstance();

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
		if (dailyMarketTable.getProject().isClone()) {
			Table rootsTable = dailyMarketTable.getProject().getCloneSource()
					.getTable(dailyMarketTable.getTableID());
			maxRowIDCache = ((DailyMarketBlackBox) rootsTable
					.getUpdateBlackBox()).maxRowIDCache;
			rowsInUpdateCache = ((DailyMarketBlackBox) rootsTable
					.getUpdateBlackBox()).rowsInUpdateCache;
			finWireUpdateIDMapping = ((DailyMarketBlackBox) rootsTable
					.getUpdateBlackBox()).finWireUpdateIDMapping;

		} else {
			this.lastUpdateID = dailyMarketTable.getUpdateLastID();

			log.info(this.getClass().getSimpleName()
					+ ".initialize() LAST UPDATE ID: " + lastUpdateID);
			long[] maxRowIDCache = new long[lastUpdateID + 1];
			long[] rowsInUpdateCache = new long[lastUpdateID + 1];
			int[] finWireUpdateIDMapping = new int[lastUpdateID + 1];

			int finwireUpdateID = calcFinwireSecFinUpdateIDForDMUpdateID(0);
			finWireUpdateIDMapping[0] = finwireUpdateID;
			rowsInUpdateCache[0] = calcRowsInUpdate(0, finwireUpdateID);
			maxRowIDCache[0] = rowsInUpdateCache[0];

			for (int i = 1; i <= lastUpdateID; i++) {
				finwireUpdateID = calcFinwireSecFinUpdateIDForDMUpdateID(i);
				finWireUpdateIDMapping[i] = finwireUpdateID;
				rowsInUpdateCache[i] = calcRowsInUpdate(i, finwireUpdateID);
				maxRowIDCache[i] = maxRowIDCache[i - 1] + rowsInUpdateCache[i];

			}

			this.rowsInUpdateCache = rowsInUpdateCache;
			this.maxRowIDCache = maxRowIDCache;
			this.finWireUpdateIDMapping = finWireUpdateIDMapping;

			debugPrintFinwireUpdateIDMapping(finWireUpdateIDMapping);
		}
		// as rowID's start at 0, the number of total rowids is:
		// maxRowIDCache[maxRowIDCache.length - 1]+1
		meanRowsPerUpdate = (maxRowIDCache[maxRowIDCache.length - 1] - 1)
				/ maxRowIDCache.length;

		// historicalRowsPerUpdate = rowsInUpdateCache[0];

		if (Constants.VALIDATE_MODE && Constants.VALIDATE_MODE_VERBOSE) {
			log.warn("VALIDATION_MODE info: " + this.getClass().getSimpleName()
					+ ".initialize() meanRowsPerUpdate " + meanRowsPerUpdate);
			for (int i = 1; i <= lastUpdateID; i++) {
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
		super.initialize(dailyMarketTable);
		if (!dailyMarketTable.getProject().isClone()) {
			log.debug(this.getClass() + " isClone?: "
					+ dailyMarketTable.getProject().isClone()
					+ " sucessfully initialized. LAST UPDATE ID: "
					+ getLastUpdateID());
		}
		return true;
	}

	private void debugPrintFinwireUpdateIDMapping(int[] finWireUpdateIDMapping)
			throws XmlException {
		String key = "DEBUG_SYMBOL_REFERENCES_TIMESTAMP_VALIDITY";
		boolean debug_symbol_ref = getProject().getXMLProperty(key) == 1;
		if (debug_symbol_ref || Constants.DEBUG || Constants.VALIDATE_MODE) {
			StringBuilder sb = new StringBuilder();
			sb.append(getNodeInfo());
			sb.append("\n\tDEBUG OUTPUT because: '")
					.append(key)
					.append("' is enabled or -DDEBUG=1 or -DVALIDATE_MODE=1.\n\tPrinting DailyMarketUpdateIDs to FinWireUpdateIDs mapping\n\tDM_U_id   |FW_Sec_U_ID\n");

			int start = 0;
			int currentFinUid = finWireUpdateIDMapping[0];
			for (int i = 0; i < finWireUpdateIDMapping.length; i++) {
				if (currentFinUid != finWireUpdateIDMapping[i]) {

					sb.append(String.format("\t%4s-%-4s | %s\n", start,
							(i - 1), currentFinUid));
					start = i;
					currentFinUid = finWireUpdateIDMapping[i];
				}
			}
			// for (int i = 0; i < finWireUpdateIDMapping.length; i++) {
			// sb.append(i).append(" | ").append(finWireUpdateIDMapping[i]).append("\n");
			// }
			log.warn(sb.toString());
		}
	}

	private long calcRowsInUpdate(int updateID, int finwireCurrentUpdateID)
			throws XmlException {
		assert updateID >= 0 : " UpdateID was < 0 " + updateID;
		if (updateID < 0) {
			throw new IllegalArgumentException("Illegal updateID '" + updateID
					+ "'. Allowed range [0, " + Integer.MAX_VALUE + "]");
		}

		// now we have the correct quarter and the quarter ending timestamp

		if (finwireCurrentUpdateID > lastUpdateID_fin_SEC - 1) {
			error("Chosen finwireCurrentUpdateID '" + finwireCurrentUpdateID
					+ "' to big. Max: " + (lastUpdateID_fin_SEC - 1));
		}
		long rows;
		if (finwireCurrentUpdateID >= lastUpdateID_fin_SEC) {
			rows = upBB_Finwire_SEC.getExistingIDsCount(finwireCurrentUpdateID);
		} else {
			rows = upBB_Finwire_SEC.getExistingIDsCount(finwireCurrentUpdateID)
					- upBB_Finwire_SEC
							.getDeletedIDsCountInUpdate(finwireCurrentUpdateID + 1);
		}
		// log.info("dm updateID: " + updateID + "\t fw_sec_updateID: "
		// + finwireCurrentUpdateID + "\t rows: " + rows);
		return rows;
	}

	/**
	 * Calculates the corresponding FINWIRE-sec/fin updateID to the given
	 * updateID; WARNING: keep in mind that FINWIRE-sec has an offset of 1
	 * compared to FINWIRE-cmp => if FINWIRE-cmp is in updateID 1,
	 * FINWIRE-sec/fin both are in updateID 0 => FINWIRE-sec/fin start one
	 * quarter later than FINWIRE-cmp, therefore finwireSecBeginDate
	 * 
	 * @param updateID
	 *            The current updateID
	 * @return The corresponding FINWIRE-sec/fin updateID
	 */
	private int calcFinwireSecFinUpdateIDForDMUpdateID(int updateID) {
		finwireCalendar.setTimeInMillis(finwireSecBeginDate);
		// set FINWIRE date to the end of the quarter
		finwireCalendar.add(Calendar.MONTH, 3);
		dailymarketCurrentCalendar.setTimeInMillis(dailymarketBeginDate);
		// log.info("DM begin date: "
		// + dailymarketCurrentCalendar.get(Calendar.DAY_OF_MONTH) + "."
		// + dailymarketCurrentCalendar.get(Calendar.MONTH) + "."
		// + dailymarketCurrentCalendar.get(Calendar.YEAR));
		dailymarketCurrentCalendar.add(Calendar.DAY_OF_MONTH, updateID);

		int finwireCurrentUpdateID = 0;

		// count the quarters before the current DailyMarket date
		while (finwireCalendar.before(dailymarketCurrentCalendar)) {
			finwireCurrentUpdateID++;
			finwireCalendar.add(Calendar.MONTH, 3);
		}

		// we should have found the quarter, where DailyMarket is starting
		// Two cases remaining:
		// 1. If both timestamps are equal, everything is OK
		// 2. If FINWIRE is after DailyMarket now, we must reference
		// the previous quarter
		if (finwireCalendar.after(dailymarketCurrentCalendar)) {
			finwireCurrentUpdateID--;
			finwireCalendar.add(Calendar.MONTH, -3);
		}
		return finwireCurrentUpdateID;
	}

	@Override
	public long getRowsInUpdate(int updateID) {
		validateUpdateID(updateID);
		return rowsInUpdateCache[updateID];
	}

	public int getFinwireUpdateIDForDMUpdateID(int updateID) {
		return finWireUpdateIDMapping[updateID];
	}

	@Override
	public long getMaxRowID(int updateID) throws IllegalArgumentException {
		assert updateID >= 0 : " UpdateID was < 0 " + updateID;
		if (updateID < 0) {
			super.getMaxID(updateID);
		}
		return maxRowIDCache[updateID];
	}

	@Override
	public long getMaxID(int updateID) {
		assert updateID >= 0 : " UpdateID was < 0 " + updateID;
		if (updateID < 0) {
			return super.getMaxID(updateID);
		}
		return getMaxRowID(updateID);
	}

	@Override
	public int getNewInWhichUpdateID(long id) {
		return getNewInWhichUpdateID_(id, meanRowsPerUpdate, maxRowIDCache);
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
			log.info("DEBUG!" + DailyMarketBlackBox.class.getSimpleName()
					+ " id:" + id + " mean:" + meanRowsPerUpdate
					+ " StarterUpdateID: " + startUpdateID);

		long upper = maxRowIDCache[startUpdateID];
		if (DEBUG_SERCH_ALGO)
			log.info("DEBUG!" + DailyMarketBlackBox.class.getSimpleName()
					+ ".getNewInWhichUpdateID( " + id + " ) maxRowIDCache["
					+ startUpdateID + "]=" + maxRowIDCache[startUpdateID]
					+ " mean:" + meanRowsPerUpdate);

		// instant hit! YEAH
		if (upper == id) {
			// System.out.println("direct HIT!!!");
			return startUpdateID;

			// provided ID is higher than highest id at estimated
			// updateid=startUpdateID, maxRowIDCache[startUpdateID]; So it must
			// originate from higher a update id.
		} else if (upper < id) {
			// System.out.println("Difference: "+(upper-id)+" mean: "+meanRowsPerUpdate
			// + " search upwards");
			// search upward
			do {
				upper = maxRowIDCache[++startUpdateID];
				if (DEBUG_SERCH_ALGO)
					log.info("DEBUG!"
							+ DailyMarketBlackBox.class.getSimpleName()
							+ ".getNewInWhichUpdateID( " + id
							+ " )Search up: currentUpper: " + upper);
			} while (upper < id);
			return startUpdateID;

			// provided ID is lower than highest id at estimated
			// updateid=startUpdateID, maxRowIDCache[startUpdateID]; So it must
			// originate from a lower update id.F
		} else {
			// System.out.println("Difference: "+(upper-id)+" mean: "+meanRowsPerUpdate
			// + " search downwards");
			long lower;
			// search downwards
			do {
				if (startUpdateID == 0) {
					return 0;
				}
				lower = maxRowIDCache[--startUpdateID];
				if (DEBUG_SERCH_ALGO)
					log.info("DEBUG!"
							+ DailyMarketBlackBox.class.getSimpleName()
							+ ".getNewInWhichUpdateID( " + id
							+ " )Search down: next lower: " + lower);
			} while (lower >= id);
			return startUpdateID + 1;
		}

	}

	// private long calcMaxRowID(int updateID) throws IllegalArgumentException {
	// assert updateID >= 0 : " UpdateID was < 0 " + updateID;
	// if (updateID < 0) {
	// throw new IllegalArgumentException("Illegal updateID '" + updateID
	// + "'. Allowed range [0, " + Integer.MAX_VALUE + "]");
	// }
	//
	// finwireCalendar.setTimeInMillis(finwireBeginDate);
	// // set FINWIRE date to the end of the quarter
	// finwireCalendar.add(Calendar.MONTH, 3);
	// dailymarketStartCalendar.setTimeInMillis(dailymarketBeginDate);
	// dailymarketCurrentCalendar.setTimeInMillis(dailymarketBeginDate);
	// dailymarketCurrentCalendar.add(Calendar.DAY_OF_MONTH, updateID);
	//
	// int finwireCurrentUpdateID = 0;
	// long totalNumberOfRows = 0;
	//
	// // count the quarters before the current DailyMarket date
	// while (finwireCalendar.before(dailymarketStartCalendar)) {
	// finwireCurrentUpdateID++;
	// finwireCalendar.add(Calendar.MONTH, 3);
	// }
	//
	// // we should have found the quarter, where DailyMarket is starting
	// // Two cases remaining:
	// // 1. If both timestamps are equal, everything is OK
	// // 2. If FINWIRE is after DailyMarket now, we must reference
	// // the previous quarter
	// if (finwireCalendar.after(dailymarketStartCalendar)) {
	// finwireCurrentUpdateID--;
	// finwireCalendar.add(Calendar.MONTH, -3);
	// }
	//
	// // now we have the correct quarter and the quarter ending timestamp
	// // now the fun begins
	// // for the calculation, we set the timestamp to the next quarter end
	// finwireCalendar.add(Calendar.MONTH, 3);
	// long daysBetween = 0;
	//
	// // here is the plan:
	// // finwireCurrentUpdateID points to the previous FINWIRE quarter
	// // finwireCalendar points to the end of the current FINWIRE quarter
	// // dailymarketStartCalendar points to the current start of DailyMarket
	// // dailymarketCurrentCalendar points to the current day in DailyMarket
	// while (finwireCalendar.before(dailymarketCurrentCalendar)) {
	// daysBetween = (finwireCalendar.getTimeInMillis() -
	// dailymarketStartCalendar
	// .getTimeInMillis()) / ONE_DAY_IN_MILLISECONDS;
	// if (finwireCurrentUpdateID >= lastUpdateID_fin_SEC) {
	// totalNumberOfRows += upBB_Finwire_SEC
	// .getExistingIDsCount(finwireCurrentUpdateID)
	// * daysBetween;
	// } else {
	// totalNumberOfRows += (upBB_Finwire_SEC
	// .getExistingIDsCount(finwireCurrentUpdateID) - upBB_Finwire_SEC
	// .getDeletedIDsCountInUpdate(finwireCurrentUpdateID + 1))
	// * daysBetween;
	// }
	// dailymarketStartCalendar.setTimeInMillis(finwireCalendar
	// .getTimeInMillis());
	// finwireCurrentUpdateID++;
	// finwireCalendar.add(Calendar.MONTH, 3);
	// }
	// daysBetween = (dailymarketCurrentCalendar.getTimeInMillis() -
	// dailymarketStartCalendar
	// .getTimeInMillis()) / ONE_DAY_IN_MILLISECONDS;
	//
	// // add remaining days
	// if (finwireCurrentUpdateID >= lastUpdateID_fin_SEC) {
	// totalNumberOfRows += upBB_Finwire_SEC
	// .getExistingIDsCount(finwireCurrentUpdateID) * daysBetween;
	// } else {
	// totalNumberOfRows += (upBB_Finwire_SEC
	// .getExistingIDsCount(finwireCurrentUpdateID) - upBB_Finwire_SEC
	// .getDeletedIDsCountInUpdate(finwireCurrentUpdateID + 1))
	// * daysBetween;
	// }
	//
	// return totalNumberOfRows;
	// }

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
			DailyMarketBlackBox ubb = new DailyMarketBlackBox();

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
