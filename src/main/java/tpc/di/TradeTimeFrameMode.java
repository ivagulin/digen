/*******************************************************************************
 * Copyright (c) 2013, BankMark and/or its affiliates. All rights reserved. 
 * BankMark PROPRIETARY/CONFIDENTIAL. Use is subject to license terms.
 *
 *
 ******************************************************************************/
package tpc.di;

import java.util.Calendar;

import org.apache.log4j.Logger;

import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.UpdateBlackBox;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.dataGenerator.beans.Update;
import pdgf.core.dbSchema.Project;
import pdgf.core.dbSchema.Table;
import pdgf.generator.ReferenceGenerator;
import pdgf.generator.ReferenceGenerator.TimeFrameMode;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.util.Constants;

/**
 * @author Michael Frank (michael.frank@bankmark.de) 
 * @version 1.0 21.08.2013
 */
public class TradeTimeFrameMode extends TimeFrameMode {
	private static final Logger log = Logger
			.getLogger(TradeTimeFrameMode.class);
	private int offset;
	private int parentFieldID;
	private boolean refTableIsUpdateTable;
	private Project p;
	private UpdateBlackBox upBB_Finwire_SEC;
	private long tradeBeginDate;
	private long finwireSecBeginDate;
	private Calendar tradeCurrentCalendar;
	private Calendar finwireCalendar;
	private int[] finWireUpdateIDMapping;
	private ReferenceGenerator parent;

	public TradeTimeFrameMode() {
		super("Trade-FinWireSecMapping");
	}

	@Override
	public void initialize(ReferenceGenerator parent) throws XmlException {
		this.parent = parent;
		offset = parent.getUpdateIDOffset();
		parentFieldID = parent.getParentFieldID();

		refTableIsUpdateTable = parent.isRefTableIsUpdateTable();

		this.p = parent.getProject();
		Table table_TRADE_SOURCE = p
				.getTable(TPC_DI_CONSTANTS.TABLE_TRADE_SOURCE);

		if (offset != 0) {
			parent.error("Reference mode" + getName() + " does not support '"
					+ ReferenceGenerator.NODE_PARSER_updateIDOffset
					+ "' feature. Please remove this.");
		}

		if (!parent.getParentField().getParent().getName()
				.equals(TPC_DI_CONSTANTS.TABLE_TRADE_SOURCE)) {
			parent.error("Reference mode '" + getName()
					+ "' can only be used in Table: '"
					+ TPC_DI_CONSTANTS.TABLE_TRADE_SOURCE
					+ " to generate references to Finwire sec");
		}

		// init FINWIRE-sec update ID mapping calculation

		// this.table_DailyMarket = t;
		Table table_FIN_SEC = p.getTable(TPC_DI_CONSTANTS.TABLE_FINWIRE_sec);

		int lastUpdateID_fin_SEC = table_FIN_SEC.getUpdateLastID();
		int lastUpdateID_TRADE_SOURCE = table_TRADE_SOURCE.getUpdateLastID();
		upBB_Finwire_SEC = table_FIN_SEC.getUpdateBlackBox();

		// get properties from config
		tradeBeginDate = (long) p.getXMLProperty("THistBeginDate");
		finwireSecBeginDate = (long) p.getXMLProperty("FW_SEC_beginDate");
		assert finwireSecBeginDate < tradeBeginDate : "FINWIRE-sec must start before Trade";

		tradeCurrentCalendar = Calendar.getInstance();
		finwireCalendar = Calendar.getInstance();

		// ####################################################################
		// Precalculate FINWIRE-sec mapping, as it is very expensive.
		// ####################################################################

		//copy exensive resources from clone source
		if (parent.getProject().isClone()
				&& (parent.getCloneSource() instanceof ReferenceGenerator)) {
			ReferenceGenerator rg = (ReferenceGenerator) parent
					.getCloneSource();
			TradeTimeFrameMode that = (TradeTimeFrameMode) rg
					.getTimeFrameMode();

			this.finWireUpdateIDMapping = that.finWireUpdateIDMapping;

		} else {

			int[] tmp_finWireUpdateIDMapping = new int[lastUpdateID_TRADE_SOURCE + 1];
			int finwireUpdateID = calcFinwireSecFinUpdateIDForTradeUpdateID(0);
			tmp_finWireUpdateIDMapping[0] = finwireUpdateID;

			for (int i = 1; i <= lastUpdateID_TRADE_SOURCE; i++) {
				finwireUpdateID = calcFinwireSecFinUpdateIDForTradeUpdateID(i);
				tmp_finWireUpdateIDMapping[i] = finwireUpdateID;
			}

			this.finWireUpdateIDMapping = tmp_finWireUpdateIDMapping;
			debugPrintUpdateIDMapping(tmp_finWireUpdateIDMapping);
		}
		
	}

	@Override
	public int chooseUpdateID(AbstractPDGFRandom r, GenerationContext gc,
			FieldValueDTO dto) throws Exception {

		Update u;
		int currentUpdateID;
		if ((u = gc.getUpdate()) != null) {
			currentUpdateID = u.getFieldUpdateID(parentFieldID);
		} else {
			currentUpdateID = gc.getUpdateID();
		}

		return getFinwireUpdateIDForTradeUpdateID(currentUpdateID);

	}

	private void debugPrintUpdateIDMapping(int[] finWireUpdateIDMapping)
			throws XmlException {
		String key = "DEBUG_SYMBOL_REFERENCES_TIMESTAMP_VALIDITY";
		boolean debug_symbol_ref = p.getXMLProperty(key) == 1;
		if (debug_symbol_ref || Constants.DEBUG || Constants.VALIDATE_MODE) {
			StringBuilder sb = new StringBuilder();
			sb.append("\n\tDEBUG OUTPUT because: '")
					.append(key)
					.append("'is enabled or -DDEBUG=1 or -DVALIDATE_MODE=1.\n\tPrinting TradeUpdateIds to FinWireUpdateIDs mapping\n\tT_U_id   |FW_Sec_U_ID\n");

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
			log.warn(sb.toString());
		}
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
	private int calcFinwireSecFinUpdateIDForTradeUpdateID(int updateID) {
		finwireCalendar.setTimeInMillis(finwireSecBeginDate);
		// set FINWIRE date to the end of the quarter
		finwireCalendar.add(Calendar.MONTH, 3);
		tradeCurrentCalendar.setTimeInMillis(tradeBeginDate);
		// log.info("DM begin date: "
		// + dailymarketCurrentCalendar.get(Calendar.DAY_OF_MONTH) + "."
		// + dailymarketCurrentCalendar.get(Calendar.MONTH) + "."
		// + dailymarketCurrentCalendar.get(Calendar.YEAR));
		tradeCurrentCalendar.add(Calendar.DAY_OF_MONTH, updateID);

		int finwireCurrentUpdateID = 0;

		// count the quarters before the current DailyMarket date
		while (finwireCalendar.before(tradeCurrentCalendar)) {
			finwireCurrentUpdateID++;
			finwireCalendar.add(Calendar.MONTH, 3);
		}

		// we should have found the quarter, where DailyMarket is starting
		// Two cases remaining:
		// 1. If both timestamps are equal, everything is OK
		// 2. If FINWIRE is after DailyMarket now, we must reference
		// the previous quarter
		if (finwireCalendar.after(tradeCurrentCalendar)) {
			finwireCurrentUpdateID--;
			finwireCalendar.add(Calendar.MONTH, -3);
		}
		return finwireCurrentUpdateID;
	}

	private int getFinwireUpdateIDForTradeUpdateID(int updateID) {
		return finWireUpdateIDMapping[updateID];
	}
}