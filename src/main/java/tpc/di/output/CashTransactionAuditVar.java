/*******************************************************************************
 * Copyright (c) 2013, bankmark and/or its affiliates. All rights reserved. 
 * bankmark UG PROPRIETARY/CONFIDENTIAL. Use is subject to license terms.
 *
 *
 ******************************************************************************/
package tpc.di.output;

import java.util.concurrent.atomic.AtomicLong;

import pdgf.core.dbSchema.Project;
import pdgf.util.Constants;
import tpc.di.output.TradeSourceOutput.TradeSourceRowDataDTO;

/**
 * @author Michael
 * @version 1.0 12.09.2014
 */
public class CashTransactionAuditVar implements TradeSourceCounter {

	private AtomicLong[] CT_RECORDS;
	private AtomicLong[] CT_Trades;
	private AtomicLong[] CT_AccountsCreations;
	private AtomicLong[] CT_UpdatedAccounts;

	/*-
	column name	description
	CT_Day	Day portion of the CT_DTS
	CT_BATCH_DATE	BATCH_DATE
	CT_RECORDS	Total number of records generated
	CT_Trades	Number of records generated as results of trades
	CT_AccountsCreations	Number of records generated as results of account creations
	CT_UpdatedAccounts	Number of distinct accounts updated
	 */
	@Override
	public void initialize(Project p, int numberOfBatches) {
		CT_RECORDS = initCounters(numberOfBatches);
		CT_Trades = initCounters(numberOfBatches);
		CT_AccountsCreations = initCounters(numberOfBatches);
		CT_UpdatedAccounts = initCounters(numberOfBatches);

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
		/*- 
		 ENTRY_8_CashTransaction {t_ca_id, ct_dts, ct_amt, ct_name};
		 ENTRY_8_CashTransaction_INCR {cdc_flag_insert, cdc_dsn_dts_ct, t_ca_id, ct_dts, ct_amt, ct_name};
		 */
		CT_RECORDS[batchID].incrementAndGet();
		CT_Trades[batchID].incrementAndGet();
	}

	@Override
	public void retrieveAuditData(int batchID, StringBuilder buf, char delimiter) {
		String DataSet = "DimTradeHistory";

		// activate if more than one batch
		appendRecord(DataSet, batchID, "", "CT_Records",
				CT_RECORDS[batchID].get(), "", buf, delimiter);
		appendRecord(DataSet, batchID, "", "CT_Trades",
				CT_Trades[batchID].get(), "", buf, delimiter);
		appendRecord(DataSet, batchID, "", "CT_AccountsCreations",
				CT_AccountsCreations[batchID].get(), "", buf, delimiter);
		appendRecord(DataSet, batchID, "", "CT_UpdatedAccounts",
				CT_UpdatedAccounts[batchID].get(), "", buf, delimiter);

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