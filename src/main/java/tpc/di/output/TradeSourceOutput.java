/*******************************************************************************
 * Copyright (c) 2013, bankmark and/or its affiliates. All rights reserved. 
 * bankmark UG PROPRIETARY/CONFIDENTIAL. Use is subject to license terms.
 *
 *
 ******************************************************************************/

package tpc.di.output;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Map.Entry;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;

import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.RowDataDTO;
import pdgf.core.dbSchema.Project;
import pdgf.core.dbSchema.Table;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.exceptions.InvalidElementException;
import pdgf.core.parser.OutputNodeParser;
import pdgf.output.FileOutputSkeleton;
import pdgf.plugin.Output;
import pdgf.util.Constants;
import pdgf.util.caching.AppendableCache;
import pdgf.util.caching.fileWriter.OutputFileWriter;
import tpc.di.TPC_DI_CONSTANTS;
import tpc.di.TPC_DI_CONSTANTS.TradeSource;
import tpc.di.TPC_DI_CONSTANTS.TradeSource.Entrys;
import tpc.di.TPC_DI_CONSTANTS.TradeSource.Fields;

/**
 * 
 * @author Michael Frank (michael.frank@bankmark.de) 
 * @version 1.0 21.03.2012
 * 
 */
public class TradeSourceOutput extends FileOutputSkeleton {
	private static final boolean DEBUG = false;

	public static final String CURRENT_OUTPUT_BATCH_ID = "CurrentOutputBatchID";;

	// private long lastHistoricalUpdateID;
	// private String NINE_NULL_ENTRYS_AS_STRING;
	private long THistEndDate;
	private long NUMBER_OF_BATCHES;
	private static final long ONE_DAY_IN_ms = Constants.ONE_DAY_IN_ms;

	private EntryCacheWrapper tradeHistWriter;
	private EntryCacheWrapper[] tradeWriters;
	private EntryCacheWrapper[] holdingHistWriters;
	private EntryCacheWrapper[] cashTransactionWriters;
	private EntryCacheWrapper[] allWriters;
	private boolean filesInitialized = false;

	private TradeSourceRowDataDTO[] tradeSourceRdtos; // one cached RDTO per

	// thread

	public TradeSourceOutput() throws ConfigurationException, XmlException {
		super(
				"Specialized Output class to split the 'TradeSource' meta table into its distinct tables");
	}

	@Override
	protected void initStage2_NodeRelations() throws ConfigurationException,
			XmlException {
		OutputNodeParser onp = (OutputNodeParser) getNodeParser(Project.NODE_PARSER_output);
		Output out;
		if (onp.isExecuted() && (out = onp.getOutput()) != null) {
			onp.setOutput(null); // delete reference
			try {
				setChildOutput(out);
				addChild(out);
			} catch (InvalidElementException e) {
				throw new ConfigurationException(e);
			}

		}
		super.initStage2_NodeRelations();
	}

	ExecutorService setFirstRowIdThreadPool;

	@Override
	public void open() throws ConfigurationException, IOException {
		super.open();
		filesInitialized = false;
		setFirstRowIdThreadPool = Executors.newFixedThreadPool(Runtime
				.getRuntime().availableProcessors());
	}

	@Override
	public void close() throws IOException {
		super.close();
		if (setFirstRowIdThreadPool != null) {
			setFirstRowIdThreadPool.shutdown();
			setFirstRowIdThreadPool=null;
		}
	}

	@Override
	protected void initialize_(int workerCount) throws ConfigurationException,
			XmlException {
		Table tradeSource = getProject().getTable(
				TPC_DI_CONSTANTS.TABLE_TRADE_SOURCE);
		if (tradeSource == null) {
			error("This Output plugin requires a table named '"
					+ TPC_DI_CONSTANTS.TABLE_TRADE_SOURCE
					+ "' to function correctly.");
		}

		filesInitialized = false;

		// Construct mapping of fieldNames to internal fieldID's to allow
		// access by array ID
		TradeSource.Fields.initialize(tradeSource);

		// get required properties

		Double tmp;
		// tmp = getPropertie(TPC_DI_CONSTANTS.PROPERTY_TSUpdateCount,
		// properties);
		// lastHistoricalUpdateID = tmp.longValue();

		tmp = TPC_DI_CONSTANTS.PROPERTY.THistEndDate.get(this);
		THistEndDate = tmp.longValue();

		tmp = TPC_DI_CONSTANTS.PROPERTY.NUMBER_OF_BATCHES.get(this);
		NUMBER_OF_BATCHES = tmp.longValue();

		// Prepare 9 null entrys:
		// int numberOfNullEntrys = 9;
		// StringBuilder buf = new StringBuilder();
		// for (int i = 0;; i++) {
		// buf.append("NULL");
		// if (i == numberOfNullEntrys) {
		// break;
		// }
		// buf.append(delimiter);
		//
		// }
		// NINE_NULL_ENTRYS_AS_STRING = buf.toString();

		// FieldValueDTO [] ENTRY_1_Trade = new
		// FieldValueDTO[TradeSource.TradeSourceFields.length];
		// FieldValueDTO [] ENTRY_2_Trade = new
		// FieldValueDTO[TradeSource.TradeSourceFields.length];
		// FieldValueDTO [] ENTRY_3_Trade = new
		// FieldValueDTO[TradeSource.TradeSourceFields.length];
		// FieldValueDTO [] ENTRY_1_Trade_INCR = new
		// FieldValueDTO[TradeSource.TradeSourceFields.length];
		// FieldValueDTO [] ENTRY_2_Trade_INCR_INSERT = new
		// FieldValueDTO[TradeSource.TradeSourceFields.length];
		// FieldValueDTO [] ENTRY_2_Trade_INCR_UPDATE = new
		// FieldValueDTO[TradeSource.TradeSourceFields.length];
		// FieldValueDTO [] ENTRY_4_TradeHist = new
		// FieldValueDTO[TradeSource.TradeSourceFields.length];
		// FieldValueDTO [] ENTRY_5_TradeHist = new
		// FieldValueDTO[TradeSource.TradeSourceFields.length];
		// FieldValueDTO [] ENTRY_6_TradeHist = new
		// FieldValueDTO[TradeSource.TradeSourceFields.length];
		// FieldValueDTO [] ENTRY_7_HoldingHist = new
		// FieldValueDTO[TradeSource.TradeSourceFields.length];
		// FieldValueDTO [] ENTRY_7_HoldingHist_INCR = new
		// FieldValueDTO[TradeSource.TradeSourceFields.length];
		// FieldValueDTO [] ENTRY_8_CashTransaction = new
		// FieldValueDTO[TradeSource.TradeSourceFields.length];
		// FieldValueDTO [] ENTRY_8_CashTransaction_INCR = new
		// FieldValueDTO[TradeSource.TradeSourceFields.length];
		Entrys.initialize(workerCount);
		tradeSourceRdtos = new TradeSourceRowDataDTO[workerCount];
		for (int i = 0; i < tradeSourceRdtos.length; i++) {
			tradeSourceRdtos[i] = new TradeSourceRowDataDTO();
		}
	}

	@Override
	protected void assembleLine(RowDataDTO r, AppendableCache buffer,
			int threadID) throws IOException {
		// empty - unused as public void append() is overridden
		throw new IllegalAccessError("-must not be used-");
	}

	@Override
	public void append(RowDataDTO r, long sortingID, int threadID)
			throws IOException {
		assert !isClosed() : this.getClass().getName()
				+ " tried to write to closed Output";
		split(r, sortingID, threadID/* , buffer */);
	}

	@Override
	public void flush(long sortingID, int threadID) throws IOException {
		for (int i = 0; i < allWriters.length; i++) {
			allWriters[i].notifyEntryFinished(threadID, sortingID);
		}
		childOutput.flush(sortingID, threadID);
	}

	private void split(RowDataDTO r, long sortingID, int threadID/*
																 * ,
																 * AppendableCache
																 * buffer
																 */)
			throws IOException {

		// ############################################################
		// Extract field values required for making the split decisions
		// ############################################################

		final FieldValueDTO[] values = r.fieldValues;
		// final long row = r.row;

		// final boolean isHistorical = r.getUpdate().getUpdateID() <=
		// lastHistoricalUpdateID;
		final boolean th_st_id_sbmt_or_cncl_isSubmited = values[TradeSource.Fields.th_st_id_sbmt_or_cncl
				.getFieldID()].toString().equals("SBMT");

		String tmp = values[TradeSource.Fields.t_tt_id.getFieldID()].toString();
		final boolean t_tt_id_isTLBorTLS = tmp.equals("TLB")
				|| tmp.equals("TLS");

		// th_dts_cmpt can be null, if null-> set to longMAX
		Object temp = values[TradeSource.Fields.th_dts_cmpt.getFieldID()]
				.getPlainValue();
		final long th_dts_cmpt = temp == null ? Long.MAX_VALUE
				: ((Number) temp).longValue();

		// ct_dts can be null, if null-> set to longMAX
		temp = values[TradeSource.Fields.ct_dts.getFieldID()].getPlainValue();
		final long ct_dts = temp == null ? Long.MAX_VALUE : ((Number) temp)
				.longValue();

		final long th_dts_sbmt_or_cncl = ((Number) values[TradeSource.Fields.th_dts_sbmt_or_cncl
				.getFieldID()].getPlainValue()).longValue();
		final long dts = ((Number) values[TradeSource.Fields.dts.getFieldID()]
				.getPlainValue()).longValue();

		// #########################
		// TRADE table entrys
		// #########################
		if (th_st_id_sbmt_or_cncl_isSubmited && th_dts_cmpt < THistEndDate) {
			// write ENTRY_3_Trade in historical load
			assembleEntry(tradeWriters[0], r, TradeSource.Entrys.ENTRY_3_Trade,
					sortingID, threadID);

		} else {
			// only pndg and sbmt/cncl timestamps are in historical load
			if (th_dts_sbmt_or_cncl <= THistEndDate) {
				// write ENTRY_2_Trade into historical load
				assembleEntry(tradeWriters[0], r,
						TradeSource.Entrys.ENTRY_2_Trade, sortingID, threadID);

				if (th_st_id_sbmt_or_cncl_isSubmited) {
					// compute if cmpt timestamp is in the time range of the
					// incremental loads
					long batch = calcBatch(th_dts_cmpt);
					if (checkBatchRange(batch)) {
						// write ENTRY_3_Trade_INCR into corresponding
						// incremental load
						assembleEntry(tradeWriters[(int) (batch)], /*
																	 * buffer,
																	 */
								r, TradeSource.Entrys.ENTRY_3_Trade_INCR,
								sortingID, threadID);
					} else {
						batchError(TradeSource.Entrys.ENTRY_3_Trade_INCR,
								batch, r);
					}
				}
			} else {
				if (dts <= THistEndDate) {
					// only pndg timestamp is in historical load
					if (t_tt_id_isTLBorTLS) {
						// write ENTRY_1_Trade into historical load
						assembleEntry(tradeWriters[0], r,
								TradeSource.Entrys.ENTRY_1_Trade, sortingID,
								threadID);

					}
					// compute if sbmt/cncl timestamp is in the time range of
					// the incremental loads
					long batch_dts_sbmt = calcBatch(th_dts_sbmt_or_cncl);
					if (checkBatchRange(batch_dts_sbmt)) {
						// write ENTRY_2_Trade_INCR into corresponding
						// incremental load
						// if limit order, cdc_flag must be "U", else "I"
						if (t_tt_id_isTLBorTLS) {
							assembleEntry(tradeWriters[(int) (batch_dts_sbmt)],

							r, TradeSource.Entrys.ENTRY_2_Trade_INCR_UPDATE,
									sortingID, threadID);

						} else {
							assembleEntry(tradeWriters[(int) (batch_dts_sbmt)],

							r, TradeSource.Entrys.ENTRY_2_Trade_INCR_INSERT,
									sortingID, threadID);

						}
					} else {
						batchError(
								TradeSource.Entrys.ENTRY_2_Trade_INCR_INSERT,
								batch_dts_sbmt, r);
					}

					if (th_st_id_sbmt_or_cncl_isSubmited) {
						// compute if cmpt timestamp is in the time range of the
						// incremental loads
						long batch_dts_cmpt = calcBatch(th_dts_cmpt);
						if (checkBatchRange(batch_dts_cmpt)) {
							// write ENTRY_3_Trade_INCR into corresponding
							// incremental load
							assembleEntry(tradeWriters[(int) (batch_dts_cmpt)],
									r, TradeSource.Entrys.ENTRY_3_Trade_INCR,
									sortingID, threadID);

						} else {
							batchError(TradeSource.Entrys.ENTRY_3_Trade_INCR,
									batch_dts_cmpt, r);
						}
					}
				} else {
					if (t_tt_id_isTLBorTLS) {
						long batch_dts = calcBatch(dts);
						if (checkBatchRange(batch_dts)) {
							// write ENTRY_1_Trade_INCR into corresponding
							// incremental load
							assembleEntry(tradeWriters[(int) (batch_dts)], r,
									TradeSource.Entrys.ENTRY_1_Trade_INCR,
									sortingID, threadID);

						} else {
							batchError(TradeSource.Entrys.ENTRY_1_Trade_INCR,
									batch_dts, r);
						}
					}

					long batch_dts_sbmt = calcBatch(th_dts_sbmt_or_cncl);
					if (checkBatchRange(batch_dts_sbmt)) {
						// write ENTRY_2_Trade_INCR into corresponding
						// incremental load
						// if limit order, cdc_flag must be "U", else "I"
						if (t_tt_id_isTLBorTLS) {
							assembleEntry(tradeWriters[(int) (batch_dts_sbmt)],

							r, TradeSource.Entrys.ENTRY_2_Trade_INCR_UPDATE,
									sortingID, threadID);

						} else {
							assembleEntry(tradeWriters[(int) (batch_dts_sbmt)],

							r, TradeSource.Entrys.ENTRY_2_Trade_INCR_INSERT,
									sortingID, threadID);

						}
					} else {
						batchError(
								TradeSource.Entrys.ENTRY_2_Trade_INCR_INSERT,
								batch_dts_sbmt, r);
					}

					if (th_st_id_sbmt_or_cncl_isSubmited) {
						// compute if cmpt timestamp is in the time range of the
						// incremental loads
						long batch_dts_cmpt = calcBatch(th_dts_cmpt);
						if (checkBatchRange(batch_dts_cmpt)) {
							// write ENTRY_3_Trade_INCR into corresponding
							// incremental load
							assembleEntry(tradeWriters[(int) (batch_dts_cmpt)],
									r, TradeSource.Entrys.ENTRY_3_Trade_INCR,
									sortingID, threadID);

						} else {
							batchError(TradeSource.Entrys.ENTRY_3_Trade_INCR,
									batch_dts_cmpt, r);
						}
					}
				}
			}
		}

		// #########################
		// TradeHistory
		// #########################
		if (dts <= THistEndDate) {
			if (t_tt_id_isTLBorTLS) {
				// write ENTRY_4_TradeHist into historical load
				assembleEntry(tradeHistWriter, r,
						TradeSource.Entrys.ENTRY_4_TradeHist, sortingID,
						threadID);
			}
		}
		if (th_dts_sbmt_or_cncl <= THistEndDate) {
			// write ENTRY_5_TradeHist into historical load
			assembleEntry(tradeHistWriter, r,
					TradeSource.Entrys.ENTRY_5_TradeHist, sortingID, threadID);
		}
		if (th_st_id_sbmt_or_cncl_isSubmited && th_dts_cmpt <= THistEndDate) {
			// write ENTRY_6_TradeHist into historical load
			assembleEntry(tradeHistWriter, r,
					TradeSource.Entrys.ENTRY_6_TradeHist, sortingID, threadID);
		}

		// #########################
		// HoldingHist
		// #########################
		if (th_st_id_sbmt_or_cncl_isSubmited) {
			if (th_dts_cmpt <= THistEndDate) {
				// write ENTRY_7_HoldingHist into historical load
				assembleEntry(holdingHistWriters[0], r,
						TradeSource.Entrys.ENTRY_7_HoldingHist, sortingID,
						threadID);

			} else {
				// compute if cmpt timestamp is in the time range of the
				// incremental loads
				long batch = calcBatch(th_dts_cmpt);
				if (checkBatchRange(batch)) {
					// write ENTRY_7_HoldingHist into corresponding incremental
					// load
					assembleEntry(holdingHistWriters[(int) (batch)], r,
							TradeSource.Entrys.ENTRY_7_HoldingHist_INCR,
							sortingID, threadID);

				} else {
					batchError(TradeSource.Entrys.ENTRY_7_HoldingHist_INCR,
							batch, r);
				}
			}
		}

		// #########################
		// CashTransaction
		// #########################
		if (th_st_id_sbmt_or_cncl_isSubmited) {

			if (ct_dts <= THistEndDate) {
				// write ENTRY_8_CashTransaction into historical load
				assembleEntry(cashTransactionWriters[0], r,
						TradeSource.Entrys.ENTRY_8_CashTransaction, sortingID,
						threadID);

			} else {
				// compute if ct timestamp is in the time range of the
				// incremental loads
				long batch = calcBatch(ct_dts);
				if (checkBatchRange(batch)) {
					// write ENTRY_8_CashTransaction_INCR into corresponding
					// incremental load
					assembleEntry(cashTransactionWriters[(int) (batch)], r,
							TradeSource.Entrys.ENTRY_8_CashTransaction_INCR,
							sortingID, threadID);
				} else {
					batchError(TradeSource.Entrys.ENTRY_8_CashTransaction_INCR,
							batch, r);
				}
			}
		}
	}

	private boolean checkBatchRange(long batch) {
		return batch <= NUMBER_OF_BATCHES;
	}

	private long calcBatch(final long th_dts_cmpt) {
		return ((th_dts_cmpt - THistEndDate) / ONE_DAY_IN_ms) + 1;
	}

	AtomicLong batchErrCounter = new AtomicLong(1);

	private void batchError(Entrys e, long batch, RowDataDTO r) {
		// log.info("BATCH ERROR #"+batchErrCounter.getAndIncrement() +
		// " Batch:" + batch + " row: " + r.row + " update: " +
		// r.getUpdate().getUpdateID()+":"+r.getUpdate().getAction() + "  " + e
		// +" values:" + Arrays.toString(r.getFieldValuesList()));

	}

	private void assembleEntry(EntryCacheWrapper entryWriter,
	/* AppendableCache buffer, */RowDataDTO rdto, Entrys entry, long sortingID,
			int threadID) throws IOException {

		AppendableCache buffer = entryWriter.getBuffer(sortingID, threadID);
		FieldValueDTO[] values = rdto.fieldValues;
		TradeSource.Fields[] selectedEntry = entry.getEntryFields();
		FieldValueDTO[] entryFvdtos = entry.getEntryFieldValueDTOs(threadID);
		FieldValueDTO fvdto;
		int lastIDX = selectedEntry.length - 1;
		for (int i = 0;; i++) {
			fvdto = selectedEntry[i].getFieldValueDTO(values);

			if (DEBUG) {
				buffer.append(fvdto.getField().getName()).append(":");
			}
			buffer.append(fvdto.toString());
			entryFvdtos[i] = fvdto;
			// // verify selection
			// if (selectedEntry[i] != TradeSource.NULLFIELD
			// && !values[selectedEntry[i].getFieldID()].getField()
			// .getName().equals(selectedEntry[i].getName())) {
			// System.out.println("Field missmatch! Expected field '"
			// + selectedEntry[i]
			// + "':"
			// + selectedEntry[i].getFieldID()
			// + " but field at values["
			// + selectedEntry[i].getFieldID()
			// + "] is: '"
			// + values[selectedEntry[i].getFieldID()].getField()
			// .getName());
			// }
			// append delimiter except last entry
			if (i == lastIDX) {
				buffer.append(NEW_LINE); // FINISH ENTRY
				// entryWriter.finishEntry(/*buffer,*/ threadID);
				forwardEntryToChildOutput(rdto, entryWriter, entry,
						entryFvdtos, sortingID, threadID);
				return;
			}
			buffer.append(delimiter);
		}
	}

	private void forwardEntryToChildOutput(RowDataDTO r,
			EntryCacheWrapper entryWriter, Entrys entry,
			FieldValueDTO[] entryFvdtos, long sortingID, int threadID)
			throws IOException {
		if (hasChildOutput) {
			childOutput.append(tradeSourceRdtos[threadID].wrap(r, entryFvdtos,
					entryWriter, entry), sortingID, threadID);
		}

	}

	// AtomicLong entryCounter = new AtomicLong();

	@Override
	public void tableChanged(int tableID, int newTableUpdateID,
			final long firstRowID) {

		// prevent execution of super class tableChanged as it would create
		// unwanted files
		// super.tableChanged(tableID, newTableUpdateID, firstRowID);

		if (!filesInitialized) {
			filesInitialized = true;

			Table tradeSource = getProject().getTable(
					TPC_DI_CONSTANTS.TABLE_TRADE_SOURCE);
			int tradeSource_T_ID = tradeSource.getTableID();
			int workerCount = getWorkersCount();
			ArrayList<EntryCacheWrapper> tmpAllWritersList = new ArrayList<TradeSourceOutput.EntryCacheWrapper>(
					(int) (NUMBER_OF_BATCHES + 1) * 3 + 1);
			// prepare output files.
			// cache them in arrays, as we have to switch them very often
			tradeWriters = new EntryCacheWrapper[(int) (NUMBER_OF_BATCHES + 1)];
			holdingHistWriters = new EntryCacheWrapper[(int) (NUMBER_OF_BATCHES + 1)];
			cashTransactionWriters = new EntryCacheWrapper[(int) (NUMBER_OF_BATCHES + 1)];

			int batchID = 0;
			try {
				// historical files, batchID==0:
				tradeHistWriter = getWrappedWriter(tradeSource_T_ID, batchID,
						TPC_DI_CONSTANTS.TradeSource.TABLE_TRADEHISTORY,
						workerCount);
				tmpAllWritersList.add(tradeHistWriter);

				tradeWriters[0] = getWrappedWriter(tradeSource_T_ID, batchID,
						TPC_DI_CONSTANTS.TradeSource.TABLE_TRADE, workerCount);
				tmpAllWritersList.add(tradeWriters[0]);

				holdingHistWriters[0] = getWrappedWriter(tradeSource_T_ID,
						batchID,
						TPC_DI_CONSTANTS.TradeSource.TABLE_HOLDINGHISTORY,
						workerCount);
				tmpAllWritersList.add(holdingHistWriters[0]);

				cashTransactionWriters[0] = getWrappedWriter(tradeSource_T_ID,
						batchID,
						TPC_DI_CONSTANTS.TradeSource.TABLE_CASHTRANSACTION,
						workerCount);
				tmpAllWritersList.add(cashTransactionWriters[0]);

				// incremental files batchID [1,NUMBER_OF_BATCHES]
				for (batchID = 1; batchID < (int) (NUMBER_OF_BATCHES + 1); batchID++) {
					tradeWriters[batchID] = getWrappedWriter(tradeSource_T_ID,
							batchID, TPC_DI_CONSTANTS.TradeSource.TABLE_TRADE,
							workerCount);
					tmpAllWritersList.add(tradeWriters[batchID]);

					holdingHistWriters[batchID] = getWrappedWriter(
							tradeSource_T_ID, batchID,
							TPC_DI_CONSTANTS.TradeSource.TABLE_HOLDINGHISTORY,
							workerCount);
					tmpAllWritersList.add(holdingHistWriters[batchID]);

					cashTransactionWriters[batchID] = getWrappedWriter(
							tradeSource_T_ID, batchID,
							TPC_DI_CONSTANTS.TradeSource.TABLE_CASHTRANSACTION,
							workerCount);
					tmpAllWritersList.add(cashTransactionWriters[batchID]);
				}
			} catch (IOException e) {
				throw new RuntimeException(
						"I/O Error while initializing file writers: ", e);
			}
			allWriters = tmpAllWritersList.toArray(new EntryCacheWrapper[0]);
		}
		if (tableID != Table.LAST_TABLE_ID) {
			// try {
			// for (final EntryCacheWrapper w : allWriters) {
			//
			// w.setFirstRowID(firstRowID);
			//
			// }
			// } catch (IOException e) {
			// // TODO Auto-generated catch block
			// e.printStackTrace();
			// }
			final CountDownLatch l = new CountDownLatch(allWriters.length);

			for (final EntryCacheWrapper w : allWriters) {

				setFirstRowIdThreadPool.submit(new Runnable() {

					@Override
					public void run() {
						try {
							// this operation is blocking and we have many
							// writers
							w.setFirstRowID(firstRowID);
							l.countDown();
						} catch (IOException e) {
							throw new RuntimeException(
									"I/O Error while initializing file writers: ",
									e);
						}

					}
				});

			}

			try {
				l.await();
			} catch (InterruptedException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
			currentTableID = tableID;
			currentTableUpdateID = newTableUpdateID;
		}

		// forward changed event
		if (hasChildOutput)
			childOutput.tableChanged(tableID, newTableUpdateID, firstRowID);
	}

	@Override
	protected void tableChanged_(int newTableID, int newTableUpdateID,
			long firstRowID, boolean fileChanged) {
	}

	// AtomicLong entryCounter = new AtomicLong();

	protected EntryCacheWrapper getWrappedWriter(int tradeSource_T_ID,
			int batchID, String name, int workerCount) throws IOException {

		EntryCacheWrapper wrapper = new EntryCacheWrapper(getFileWriter(
				getFilePath(tradeSource_T_ID, batchID, name), tradeSource_T_ID,
				batchID), batchID, workerCount);
		// log.info(wrapper.writer.getFile());

		return wrapper;
	}

	// @Override
	// protected void assembleLine(RowDataDTO r, AppendableCache /*buffer,*/
	// int threadID) throws IOException {
	// }

	@Override
	public long getWritenBytes() {

		long bytes = 0;
		for (Entry<String, OutputFileWriter> e : fileWriters.entrySet()) {
			bytes += e.getValue().getWrittenBytes();
		}
		return bytes + bytesTotalSoFar;
	}

	@Override
	protected void configParsers_() throws ConfigurationException {
		addNodeParser(new OutputNodeParser(false, true,
				Project.NODE_PARSER_output, Project.NODE_PARSER_output_desc,
				this));
	}

	public class TradeSourceRowDataDTO extends RowDataDTO {
		private String fileName;
		private Entrys entry;
		private int batchID;
		private FieldValueDTO[] tradeSourceFVDTOs;

		public RowDataDTO wrap(RowDataDTO r, FieldValueDTO[] entryFvdtos,
				EntryCacheWrapper entryWriter, Entrys entry) {
			
			this.fieldValues = entryFvdtos;
			this.row = r.row;
			this.tradeSourceFVDTOs = r.fieldValues;
			this.fileName = entryWriter.getFileName();
			this.batchID = entryWriter.getBatchID();
			this.entry = entry;
			return this;

		}
		public FieldValueDTO[] getTradeSourceFvdtos(){
			return tradeSourceFVDTOs;
		}
	
		public String getFieldValue(Fields field) {
			return field.getFieldValue(tradeSourceFVDTOs);
		}

		public FieldValueDTO getFieldValueDTO(Fields field) {
			return field.getFieldValueDTO(tradeSourceFVDTOs);
		}

		public String getFileName() {
			return fileName;
		}

		public Entrys getEntry() {
			return entry;
		}

		public int getBatchID() {
			return batchID;
		}
	}

	public static class EntryCacheWrapper {

		// private ArrayList<ByteBuffer>[] perThreadEntryBufffer;
		private OutputFileWriter writer;
		private int batchID;

		public EntryCacheWrapper(OutputFileWriter writer, int batchID,
				int threadCount) {
			this.writer = writer;
			writer.setProperty(CURRENT_OUTPUT_BATCH_ID, batchID);
			this.batchID = batchID;
			// this.perThreadEntryBufffer = new ArrayList[threadCount];
			// for (int i = 0; i < perThreadEntryBufffer.length; i++) {
			// perThreadEntryBufffer[i] = new ArrayList<ByteBuffer>(3);
			// }
		}

		public AppendableCache getBuffer(long sortingID, int threadID) {
			return writer.getOutputBuilderCache(sortingID, threadID);
		}

		public int getBatchID() {

			return batchID;
		}

		public String getFileName() {
			return writer.getFileName();
		}

		public void setFirstRowID(long firstRowID) throws IOException {
			writer.setFirstRow(firstRowID);
		}

		public void notifyEntryFinished(int threadID, long sortingID)
				throws IOException {
			writer.notifyEntryFinished(threadID, sortingID);
		}
	}
}
