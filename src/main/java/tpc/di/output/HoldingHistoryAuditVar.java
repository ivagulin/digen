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
 * @author Michael Frank (michael.frank@bankmark.de) 
 * @version 1.0 21.04.2012
 */
public class HoldingHistoryAuditVar implements TradeSourceCounter {

	
	private AtomicLong [] HH_records;
	
	@Override
	public void initialize(Project p, int numberOfBatches) {
		HH_records = initCounters(numberOfBatches);
		
	}
	
	private static AtomicLong[] initCounters(int size) {
		AtomicLong[] counter = new AtomicLong[size];
		for (int i = 0; i < counter.length; i++) {
			counter[i] = new AtomicLong();
		}
		return counter;
	}
	

	@Override
	public void NewLineAuditData(TradeSourceRowDataDTO rdto, int batchID) {
		HH_records[batchID].incrementAndGet();
		
	}

	@Override
	public void retrieveAuditData(int batchID, 	StringBuilder buf,char delimiter) {

		String DataSet = "FactHoldings";
		
		appendRecord(DataSet, batchID, "", "HH_RECORDS",
				HH_records[batchID].get(), "", buf, delimiter);
			
	}
	
	private void appendRecord(String DataSet, int batchID, String Date,
			String Attribute, long Value, String DValue, StringBuilder buf, char delimiter) {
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
