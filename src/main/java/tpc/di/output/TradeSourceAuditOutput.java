/*******************************************************************************
 * Copyright (c) 2013, bankmark and/or its affiliates. All rights reserved. 
 * bankmark UG PROPRIETARY/CONFIDENTIAL. Use is subject to license terms.
 *
 *
 ******************************************************************************/

package tpc.di.output;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.RowDataDTO;
import pdgf.core.dbSchema.Project;
import pdgf.core.dbSchema.Table;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.output.FileOutputSkeleton;
import pdgf.util.Constants;
import pdgf.util.caching.AppendableCache;
import pdgf.util.caching.fileWriter.OutputFileWriter;
import tpc.di.TPC_DI_CONSTANTS;
import tpc.di.TPC_DI_CONSTANTS.TradeSource.Entrys;
import tpc.di.output.TradeSourceOutput.TradeSourceRowDataDTO;

/**
 * 
 * 
 * @author Michael Frank (michael.frank@bankmark.de) 
 * @version 1.0 Sept 15 2011
 */
public class TradeSourceAuditOutput extends FileOutputSkeleton {

	private static final String CURRENT_OUTPUT_BATCH_ID = TradeSourceOutput.CURRENT_OUTPUT_BATCH_ID;

	private static final String TRADE_SOURCE_COUNTER = "TRADE_SOURCE_COUNTER";

	// be very careful with static!. Output classes are a synchronization point
	// in this multithreaded framework.
	// public AuditVar TradeAuditVar;

	private int NUMBER_OF_BATCHES;
	private boolean filesInitialized;

	private OutputFileWriter[] tradeAuditWriters;
	private OutputFileWriter[] holdingHistAuditWriters;
	private OutputFileWriter[] cashTransactionWriters;
	private OutputFileWriter tradeHistAuditWriter;

	private TradeSourceCounter tradeAuditVar = null;
	private TradeSourceCounter tradeHistoryAudtiVar = null;
	private TradeSourceCounter holdingHistoryAuditVar = null;
	private TradeSourceCounter cashTransactionAuditVar = null;

	private AtomicLong[] perBatchRecordCounters;

	public TradeSourceAuditOutput() throws ConfigurationException {
		super("TODO");
	}

	protected void initializeAuditVars() {
		Project project = getProject();
		tradeAuditVar = new TradeAuditVar();
		tradeAuditVar.initialize(project, NUMBER_OF_BATCHES);

		holdingHistoryAuditVar = new HoldingHistoryAuditVar();
		holdingHistoryAuditVar.initialize(project, NUMBER_OF_BATCHES);

		tradeHistoryAudtiVar = new TradeHistoryAuditVar();
		tradeHistoryAudtiVar.initialize(project, NUMBER_OF_BATCHES);

		cashTransactionAuditVar = new CashTransactionAuditVar();
		cashTransactionAuditVar.initialize(project, NUMBER_OF_BATCHES);
	}

	@Override
	protected void initialize_(int workerCount) throws ConfigurationException,
			XmlException {

		Table tradeSource = getProject().getTable(
				TPC_DI_CONSTANTS.TABLE_TRADE_SOURCE);

		// ################
		// check required resources and dependencies
		// ###############
		if (tradeSource == null) {
			error("This Output plugin requires a table named '"
					+ TPC_DI_CONSTANTS.TABLE_TRADE_SOURCE
					+ "' to function correctly.");
		}
		if (!(this.getParent() instanceof TradeSourceOutput)) {
			error("This Output plugin must be child of output class:"
					+ TradeSourceOutput.class.getName());
		}

		filesInitialized = false;

		// get required properties
		NUMBER_OF_BATCHES = TPC_DI_CONSTANTS.PROPERTY.NUMBER_OF_BATCHES.get(
				this).intValue() + 1; // +1 to include historical Batch1/

		perBatchRecordCounters = new AtomicLong[NUMBER_OF_BATCHES];
		for (int i = 0; i < perBatchRecordCounters.length; i++) {
			perBatchRecordCounters[i] = new AtomicLong();
		}

	}

	@Override
	public void open() throws ConfigurationException, IOException {
		super.open();
		filesInitialized = false;
		initializeAuditVars();
	}

	@Override
	public void append(RowDataDTO castMeRDTO, long sortingID, int threadID)
			throws IOException {

		// ##################################
		// IMPORTANT! READ ME!
		// ##################################
		// This method gets called concurrently by the worker threads!. Use
		// provided threadID to access perThread resources to avoid
		// synchronization, or use thread safe structures like AtomicLong and
		// ConcurrentHashMap

		// Extract meta information append by TradeSourceOuput
		TradeSourceRowDataDTO rdto = (TradeSourceRowDataDTO) castMeRDTO;
		

		// [0, NumberOfBatchs], 0==Historical, 1==firstBatch, 2==secondBatch
		int batchID = rdto.getBatchID();

		// FEATURE: record total number of records per batch
		perBatchRecordCounters[batchID].incrementAndGet();

		// ################################################################
		// every entry has a different number and order of FieldValueDTOs @see
		// tpc.di.TPC_DI_CONSTANTS.TradeSource.Entrys enum for layout of Fields
		// #################################################################

		// every entry represents a distinct line in one of the four TradeSoure
		// Tables: trade tradeHistory holdingHistory and CashTransaction
		Entrys entry = rdto.getEntry();
		switch (entry) {
		// Autogenerated template by: Entrys.generateSwitchTemplate();
		case ENTRY_1_Trade:
		case ENTRY_2_Trade:
		case ENTRY_3_Trade:
		case ENTRY_1_Trade_INCR:
		case ENTRY_2_Trade_INCR_INSERT:
		case ENTRY_2_Trade_INCR_UPDATE:
		case ENTRY_3_Trade_INCR:
			if (tradeAuditVar != null)
				tradeAuditVar.NewLineAuditData(rdto, batchID);
			break;

		case ENTRY_4_TradeHist:
		case ENTRY_5_TradeHist:
		case ENTRY_6_TradeHist:
			if (tradeHistoryAudtiVar != null)
				tradeHistoryAudtiVar.NewLineAuditData(rdto, batchID);
			break;

		case ENTRY_7_HoldingHist:
		case ENTRY_7_HoldingHist_INCR:
			if (holdingHistoryAuditVar != null)
				holdingHistoryAuditVar.NewLineAuditData(rdto, batchID);
			break;

		case ENTRY_8_CashTransaction:
		case ENTRY_8_CashTransaction_INCR:
			if (cashTransactionAuditVar != null)
				cashTransactionAuditVar.NewLineAuditData(rdto, batchID);
			break;
		default:
			throw new RuntimeException(
					"Developer exception. Unhandled switch case '" + entry
							+ "' in " + Entrys.class.getName() + " enum");

		}
	}

	@Override
	public String getFooter(OutputFileWriter writer) {

		// FEATURE: record total number of records per batch
		String key = tpc.di.TPC_DI_CONSTANTS.AUDIT.TOTAL_RECORDS_PER_BATCH
				.toString();
		Object o = tpc.di.output.AuditPersistenceStore.instance().getStore()
				.get(key);
		List[] recordCounters = (List[]) o;

		for (int batchID = 0; batchID < NUMBER_OF_BATCHES; batchID++) {
			long RECORDS = perBatchRecordCounters[batchID].getAndSet(0);// get
																		// and
																		// do
																		// reset
			recordCounters[batchID].add(RECORDS);

		}

		if (Constants.BENCHMARK_OUTPUT_IO_DISABLED) {
			return "";
		}
		StringBuilder buf = new StringBuilder();

		// batchID[0,NumberOfBatches[ 0==historical, 1==firstBatch, ..
		// so we add +1 for range: [1,NumberOfBatches]
		int batchID = (Integer) writer.getProperty(CURRENT_OUTPUT_BATCH_ID);

		Object tmp = writer.getProperty(TRADE_SOURCE_COUNTER);

		if (tmp != null) {
			TradeSourceCounter auditEntry = (TradeSourceCounter) tmp;
			auditEntry.retrieveAuditData(batchID, buf, delimiter);
		}
		return buf.toString();

	}

	@Override
	public void tableChanged(int tableID, int newTableUpdateID, long firstRowID) {

		// prevent execution of super class tableChanged as it would create
		// unwanted files.
		// super.tableChanged(tableID, newTableUpdateID, firstRowID);

		// initialize all required writers for the statistics files at once.
		if (!filesInitialized) {
			filesInitialized = true;

			Table tradeSource = getProject().getTable(
					TPC_DI_CONSTANTS.TABLE_TRADE_SOURCE);
			int tradeSource_T_ID = tradeSource.getTableID();
			int workerCount = getWorkersCount();

			// prepare output files.
			// cache them in arrays, as we have to switch them very often
			tradeAuditWriters = new OutputFileWriter[(int) (NUMBER_OF_BATCHES) + 1];
			holdingHistAuditWriters = new OutputFileWriter[(int) (NUMBER_OF_BATCHES)];
			cashTransactionWriters = new OutputFileWriter[(int) (NUMBER_OF_BATCHES)];

		//	int batchID = 0; // historical batch id
			try {

								
				// historical files, batchID==0:
				 if (tradeHistoryAudtiVar != null) {
				 tradeHistAuditWriter = getWrappedWriter(
				 tradeHistoryAudtiVar, tradeSource_T_ID, 0,
				 TPC_DI_CONSTANTS.TradeSource.TABLE_TRADEHISTORY,
				 workerCount);
				 }

				// incremental files batchID [1,NUMBER_OF_BATCHES]
				for (int batchID = 0; batchID < (int) (NUMBER_OF_BATCHES); batchID++) {
					if (tradeAuditVar != null) {
						tradeAuditWriters[batchID] = getWrappedWriter(
								tradeAuditVar, tradeSource_T_ID, batchID,
								TPC_DI_CONSTANTS.TradeSource.TABLE_TRADE,
								workerCount);
					}

					if (holdingHistoryAuditVar != null) {
						holdingHistAuditWriters[batchID] = getWrappedWriter(
								holdingHistoryAuditVar,
								tradeSource_T_ID,
								batchID,
								TPC_DI_CONSTANTS.TradeSource.TABLE_HOLDINGHISTORY,
								workerCount);
					}

					 if (cashTransactionAuditVar != null) {
					 cashTransactionWriters[batchID] = getWrappedWriter(
					 cashTransactionAuditVar,
					 tradeSource_T_ID,
					 batchID,
					 TPC_DI_CONSTANTS.TradeSource.TABLE_CASHTRANSACTION,
					 workerCount);
					 }
				}

				 
				//
				// // incremental files batchID [1,NUMBER_OF_BATCHES]
				// for (batchID = 0; batchID < (int) (NUMBER_OF_BATCHES);
				// batchID++) {
				// if (tradeAuditVar != null) {
				// tradeAuditWriters[batchID] = getWrappedWriter(
				// tradeAuditVar, tradeSource_T_ID, batchID,
				// TPC_DI_CONSTANTS.TradeSource.TABLE_TRADE,
				// workerCount);
				// }
				//
				// if (holdingHistoryAuditVar != null) {
				// holdingHistAuditWriters[batchID] = getWrappedWriter(
				// holdingHistoryAuditVar,
				// tradeSource_T_ID,
				// batchID,
				// TPC_DI_CONSTANTS.TradeSource.TABLE_HOLDINGHISTORY,
				// workerCount);
				// }
				// if (cashTransactionAuditVar != null) {
				// cashTransactionWriters[batchID] = getWrappedWriter(
				// cashTransactionAuditVar,
				// tradeSource_T_ID,
				// batchID,
				// TPC_DI_CONSTANTS.TradeSource.TABLE_CASHTRANSACTION,
				// workerCount);
				// }
				// }
			} catch (IOException e) {
				throw new RuntimeException(
						"I/O Error while initializing file writers: ", e);
			}

		}
		if (tableID != Table.LAST_TABLE_ID) {
			currentTableID = tableID;
			currentTableUpdateID = newTableUpdateID;
		}
	}

	private OutputFileWriter getWrappedWriter(
			TradeSourceCounter tradeSourceCounter, int tradeSource_T_ID,
			int batchID, String name, int workerCount) throws IOException {

		OutputFileWriter writer = getFileWriter(
				getFilePath(tradeSource_T_ID, batchID, name), tradeSource_T_ID,
				batchID);
		writer.setProperty(TRADE_SOURCE_COUNTER, tradeSourceCounter);
		writer.setProperty(CURRENT_OUTPUT_BATCH_ID, batchID);
		return writer;
	}

	protected void assembleLine(RowDataDTO r,
			AppendableCache encodingCharLineCache, int threadID)
			throws IOException {
		throw new IOException("This method must not be used");
	}

	@Override
	protected void tableChanged_(int newTableID, int newTableUpdateID,
			long firstRowID, boolean fileChanged) {
	}

	@Override
	protected void configParsers_() throws ConfigurationException {
	}

}
