/*******************************************************************************
 * Copyright (c) 2013, bankmark and/or its affiliates. All rights reserved. 
 * bankmark UG PROPRIETARY/CONFIDENTIAL. Use is subject to license terms.
 *
 *
 ******************************************************************************/
package tpc.di.output;

import java.util.concurrent.atomic.AtomicLong;

import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dbSchema.Project;
import pdgf.util.Constants;
import tpc.di.TPC_DI_CONSTANTS.TradeSource;
import tpc.di.output.TradeSourceOutput.TradeSourceRowDataDTO;

/**
 * @author Michael
 * @version 1.0 12.09.2014
 */
public class TradeHistoryAuditVar implements TradeSourceCounter {

	private AtomicLong TH_RECORDS;
	private AtomicLong TH_TLBTrades;
	private AtomicLong TH_TLSTrades;
	private AtomicLong TH_TMBTrades;
	private AtomicLong TH_TMSTrades;
	private AtomicLong TH_CanceledLTrades;

	/*-
	T_BATCH_DATE	BATCH_DATE
	TH_RECORDS	Total number of records generated
	TH_TLBTrades	Number of Limit Buy trades + all states
	TH_TLSTrades	Number of Limit Sell trades
	TH_TMBTrades	Number of Market buy trades
	TH_TMSTrades	Number of Market Sell trades
	TH_CanceledLTrades	Number of canceled Limit trades
	 */
	@Override
	public void initialize(Project p, int numberOfBatches) {
		// TH_RECORDS = initCounters(numberOfBatches);
		// TH_TLBTrades = initCounters(numberOfBatches);
		// TH_TLSTrades = initCounters(numberOfBatches);
		// TH_TMBTrades = initCounters(numberOfBatches);
		// TH_CanceledLTrades = initCounters(numberOfBatches);
		TH_RECORDS = new AtomicLong();
		TH_TLBTrades = new AtomicLong();
		TH_TLSTrades = new AtomicLong();
		TH_TMBTrades = new AtomicLong();
		TH_TMSTrades = new AtomicLong();
		TH_CanceledLTrades = new AtomicLong();
	}

	private static AtomicLong[] initCounters(int size) {
		AtomicLong[] counter = new AtomicLong[size];
		for (int i = 0; i < counter.length; i++) {
			counter[i] = new AtomicLong();
			counter[i].set(0);
		}
		return counter;
	}

	@Override
	public void NewLineAuditData(TradeSourceRowDataDTO rdto, int batchID) {
		if(batchID!=0){
			throw new IllegalArgumentException("Illegal batch id for historical trades:" + batchID);
		}
		/*-
		 ENTRY_4_TradeHist {t_id, dts, 					th_st_id_pndg};
		 ENTRY_5_TradeHist {t_id, th_dts_sbmt_or_cncl, 	th_st_id_sbmt_or_cncl};
		 ENTRY_6_TradeHist {t_id, th_dts_cmpt, 			th_st_id_cmpt};
		 */
		FieldValueDTO[] tradeSourceFvdtos = rdto.getTradeSourceFvdtos();
		String t_tt_id = tradeSourceFvdtos[TradeSource.Fields.t_tt_id
				.getFieldID()].toString();

		// possible values for t_tt_id:
		// TLB
		// TLS
		// TMB
		// TMS

		String statusFlag = rdto.fieldValues[2].toString();
		// possible values for statusFlag
		// "PNDG"
		// "SBMT"
		// "CNCL"
		// "CMPT"

		TH_RECORDS.incrementAndGet();

		if (statusFlag.equals("CNCL")) {
			TH_CanceledLTrades.incrementAndGet();
		}

		if (t_tt_id.charAt(1) == 'L') {
			// limit
			if (t_tt_id.charAt(2) == 'B') {
				// BUY
				TH_TLBTrades.incrementAndGet();
			} else {
				// sell
				TH_TLSTrades.incrementAndGet();
			}
		} else {
			// market
			if (t_tt_id.charAt(2) == 'B') {
				// BUY
				TH_TMBTrades.incrementAndGet();
			} else {
				// sell
				TH_TMSTrades.incrementAndGet();
			}
		}
	}

	@Override
	public void retrieveAuditData(int batchID, StringBuilder buf, char delimiter) {
		String DataSet = "DimTradeHistory";

		// activate if more than one batch
		// appendRecord(DataSet, batchID, "", "TH_Records",
		// TH_RECORDS[batchID].get(), "", buf, delimiter);
		// appendRecord(DataSet, batchID, "", "TH_TLBTrades",
		// TH_TLBTrades[batchID].get(),"", buf, delimiter);
		// appendRecord(DataSet, batchID, "", "TH_TLSTrades",
		// TH_TLSTrades[batchID].get(), "", buf, delimiter);
		// appendRecord(DataSet, batchID, "", "TH_TMBTrades",
		// TH_TMBTrades[batchID].get(), "", buf, delimiter);
		// appendRecord(DataSet, batchID, "", "TH_TMSTrades",
		// TH_TMSTrades[batchID].get(), "", buf, delimiter);
		// appendRecord(DataSet, batchID, "", "TH_CanceledLTrades",
		// TH_CanceledLTrades[batchID].get(), "", buf, delimiter);

		appendRecord(DataSet, batchID, "", "TH_Records", TH_RECORDS.get(), "",
				buf, delimiter);
		appendRecord(DataSet, batchID, "", "TH_TLBTrades", TH_TLBTrades.get(),
				"", buf, delimiter);
		appendRecord(DataSet, batchID, "", "TH_TLSTrades", TH_TLSTrades.get(),
				"", buf, delimiter);
		appendRecord(DataSet, batchID, "", "TH_TMBTrades", TH_TMBTrades.get(),
				"", buf, delimiter);
		appendRecord(DataSet, batchID, "", "TH_TMSTrades", TH_TMSTrades.get(),
				"", buf, delimiter);
		appendRecord(DataSet, batchID, "", "TH_CanceledLTrades",
				TH_CanceledLTrades.get(), "", buf, delimiter);
	}

	private void appendRecord(String DataSet, int batchID, String Date,
			String Attribute, long Value, String DValue, StringBuilder buf,
			char delimiter) {
		buf.append(DataSet);
		buf.append(delimiter);
		buf.append(batchID + 1);
		buf.append(delimiter);
		buf.append(Date);
		buf.append(delimiter);
		buf.append(Attribute);
		buf.append(delimiter);
		buf.append(Value);
		buf.append(delimiter);
		buf.append(DValue);
		// buf.append(delimiter);
		buf.append(Constants.DEFAULT_LINESEPARATOR);
	}

}
