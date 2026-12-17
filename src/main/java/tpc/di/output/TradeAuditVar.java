package tpc.di.output;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import pdgf.core.dataGenerator.beans.RowDataDTO;
import pdgf.core.dbSchema.Project;
import pdgf.util.Constants;
import tpc.di.TPC_DI_CONSTANTS.TradeSource.Entrys;
import tpc.di.TPC_DI_CONSTANTS.TradeSource.Fields;
import tpc.di.output.TradeSourceOutput.TradeSourceRowDataDTO;

public class TradeAuditVar implements TradeSourceCounter {
	private AtomicLong[] Trade_T_Records;
	// private AtomicLong [] Trade_T_Records ;
	private AtomicLong[] Trade_T_NEW;
	private AtomicLong[] Trade_T_CanceledTrades;
	private AtomicLong[] Trade_T_InvalidCommision;
	private AtomicLong[] Trade_T_InvalidCharge;
	// private int Number_Of_Batches;
	// private Project theProject;
	ConcurrentHashMap<Integer, Integer>[] MyTradeKeyList;
 
	@Override
	public void initialize(Project p, int numberOfBatches) {
		Trade_T_Records = initCounters(numberOfBatches);
		Trade_T_NEW = initCounters(numberOfBatches);
		Trade_T_CanceledTrades = initCounters(numberOfBatches);
		Trade_T_InvalidCommision = initCounters(numberOfBatches);
		Trade_T_InvalidCharge = initCounters(numberOfBatches);

		MyTradeKeyList = new ConcurrentHashMap[numberOfBatches];
		for (int i = 0; i < numberOfBatches; i++) {
			MyTradeKeyList[i] = new ConcurrentHashMap<Integer, Integer>();
		}
	}

	private static AtomicLong[] initCounters(int size) {
		AtomicLong[] counter = new AtomicLong[size];
		for (int i = 0; i < counter.length; i++) {
			counter[i] = new AtomicLong();
			counter[i].set(0);
		}
		return counter;
	}

	// // Trade table entrys
	// ENTRY_1_Trade(new Fields[] { Fields.t_id, Fields.dts,
	// Fields.th_st_id_pndg, Fields.t_tt_id, Fields.t_is_cash,
	// Fields.t_s_symb, Fields.t_qty, Fields.t_bid_price,
	// Fields.t_ca_id, Fields.t_exec_name, Fields.NULLFIELD,
	// Fields.NULLFIELD, Fields.NULLFIELD, Fields.NULLFIELD }),
	// ENTRY_2_Trade(new Fields[] { Fields.t_id,
	// Fields.th_dts_sbmt_or_cncl, Fields.th_st_id_sbmt_or_cncl,
	// Fields.t_tt_id, Fields.t_is_cash, Fields.t_s_symb,
	// Fields.t_qty, Fields.t_bid_price, Fields.t_ca_id,
	// Fields.t_exec_name, Fields.NULLFIELD, Fields.NULLFIELD,
	// Fields.NULLFIELD, Fields.NULLFIELD }),
	// ENTRY_3_Trade(new Fields[] { Fields.t_id, Fields.th_dts_cmpt,
	// Fields.th_st_id_cmpt, Fields.t_tt_id, Fields.t_is_cash,
	// Fields.t_s_symb, Fields.t_qty, Fields.t_bid_price,
	// Fields.t_ca_id, Fields.t_exec_name, Fields.t_trade_price,
	// Fields.t_chrg, Fields.t_comm, Fields.t_tax }),
	//
	// ENTRY_1_Trade_INCR(new Fields[] { Fields.cdc_flag_insert,
	// Fields.cdc_dsn_dts, Fields.t_id, Fields.dts,
	// Fields.th_st_id_pndg, Fields.t_tt_id, Fields.t_is_cash,
	// Fields.t_s_symb, Fields.t_qty, Fields.t_bid_price,
	// Fields.t_ca_id, Fields.t_exec_name, Fields.NULLFIELD,
	// Fields.NULLFIELD, Fields.NULLFIELD, Fields.NULLFIELD }),
	//
	// ENTRY_2_Trade_INCR_INSERT(new Fields[] { Fields.cdc_flag_insert,
	// Fields.cdc_dsn_dts_sbmt_or_cncl, Fields.t_id,
	// Fields.th_dts_sbmt_or_cncl, Fields.th_st_id_sbmt_or_cncl,
	// Fields.t_tt_id, Fields.t_is_cash, Fields.t_s_symb,
	// Fields.t_qty, Fields.t_bid_price, Fields.t_ca_id,
	// Fields.t_exec_name, Fields.NULLFIELD, Fields.NULLFIELD,
	// Fields.NULLFIELD, Fields.NULLFIELD }),
	//
	// ENTRY_2_Trade_INCR_UPDATE(new Fields[] { Fields.cdc_flag_update,
	// Fields.cdc_dsn_dts_sbmt_or_cncl, Fields.t_id,
	// Fields.th_dts_sbmt_or_cncl, Fields.th_st_id_sbmt_or_cncl,
	// Fields.t_tt_id, Fields.t_is_cash, Fields.t_s_symb,
	// Fields.t_qty, Fields.t_bid_price, Fields.t_ca_id,
	// Fields.t_exec_name, Fields.NULLFIELD, Fields.NULLFIELD,
	// Fields.NULLFIELD, Fields.NULLFIELD }),
	// ENTRY_3_Trade_INCR(new Fields[] { Fields.cdc_flag_update,
	// Fields.cdc_dsn_dts_cmpt, Fields.t_id, Fields.th_dts_cmpt,
	// Fields.th_st_id_cmpt, Fields.t_tt_id, Fields.t_is_cash,
	// Fields.t_s_symb, Fields.t_qty, Fields.t_bid_price,
	// Fields.t_ca_id, Fields.t_exec_name, Fields.t_trade_price,
	// Fields.t_chrg, Fields.t_comm, Fields.t_tax }),
	@Override
	public void NewLineAuditData(TradeSourceRowDataDTO rdto, int batchID) {

		// ////////////////////////////////
		// Workitem from 38 to 42
		// 38 DimTrades, b, null, T_RECORDS, v, null The number of records in
		// Trades.txt in batch b
		// 39 DimTrades, b, null, T_NEW, v, null The number of records in
		// Trades.txt in batch b where the T_ID value has not occurred before.
		// In batch 1, T_NEW == T_RECORDS
		// 40 DimTrades, b, null, T_CanceledTrades, v, null The number of CNCL
		// records in Trades.txt in batch b
		// 41 DimTrades, b, null, T_InvalidCommision, v, null The number of
		// records in Trades.txt in batch b where the commission exceeds the
		// trade value
		// 42 DimTrades, b, null, T_InvalidCharge, v, null The number of records
		// in Trades.txt in batch b where the charge exceeds the trade value
		Entrys entry = rdto.getEntry();

		// Autogenerated template by: Entrys.generateSwitchTemplate();

		// workitem 38
		// for all entries
		Trade_T_Records[batchID].incrementAndGet();

		// workitem 39
		// Samuel: For #39, the committee suggests to count the number of "I"
		// (Inserts) for the CDC_FLAG field. That should equal to the number of
		// T_NEW.
		if (batchID == 0) {
			Trade_T_NEW[(int) batchID].incrementAndGet();
			// this.CheckItForFirstTime(rdto, 0, batchID);
		} else {
			// for ENTRY_1_Trade_INCR and ENTRY_2_Trade_INCR_INSERT
			if (entry == Entrys.ENTRY_1_Trade_INCR
					|| entry == Entrys.ENTRY_2_Trade_INCR_INSERT) {
				if (rdto.getFieldValue(Fields.cdc_flag_insert).equals("I"))
					this.Trade_T_NEW[(int) batchID].incrementAndGet();
			}
		}

		// workitem 40
		// for ENTRY_2_Trade_INCR_UPDATE, ENTRY_2_Trade_INCR_INSERT and
		// ENTRY_2_Trade

		if (entry == Entrys.ENTRY_2_Trade
				|| entry == Entrys.ENTRY_2_Trade_INCR_INSERT
				|| entry == Entrys.ENTRY_2_Trade_INCR_UPDATE) {
			if (rdto.getFieldValue(Fields.th_st_id_sbmt_or_cncl).equals("CNCL")) {
				this.Trade_T_CanceledTrades[(int) batchID].incrementAndGet();
			}
		}

		// workitem 41 and workitem 42
		// for ENTRY_3_Trade and ENTRY_3_Trade_INCR
		if (entry == Entrys.ENTRY_3_Trade || entry == Entrys.ENTRY_3_Trade_INCR) {

			// TODO Audit: in most cases the FieldValue dto contains the
			// unformatted plain raw data. So you don't have to parse the
			// generated string The faster version: double tradePrice =
			// ((Double)rdto.getFieldValueDTO(Fields.t_trade_price).plainValue).doubleValue();

			double tradePrice = ((Number) rdto
					.getFieldValueDTO(Fields.t_trade_price).plainValue)
					.doubleValue();
			long tQty = ((Number) rdto.getFieldValueDTO(Fields.t_qty).plainValue)
					.longValue();
			double tradeValue = tradePrice * tQty; 
			// Double.parseDouble(rdto.fieldValues[12].getValue().toString())
			// *
			// Double.parseDouble(rdto.fieldValues[8].getValue().toString());

			double Commision = ((Number) rdto.getFieldValueDTO(Fields.t_comm).plainValue)
					.doubleValue();
			double Charge = ((Number) rdto.getFieldValueDTO(Fields.t_chrg).plainValue)
					.doubleValue();

			if (Commision > tradeValue) {
				this.Trade_T_InvalidCommision[(int) batchID].incrementAndGet();// T_InvalidCommision.incrementAndGet();
			}

			if (Charge > tradeValue) {
				this.Trade_T_InvalidCharge[(int) batchID].incrementAndGet(); // counter[4].incrementAndGet();
			}

		}

	}

	@Override
	public void retrieveAuditData(int batchID, StringBuilder buf, char delimiter) {

		String DataSet = "DimTrade";

		appendRecord(DataSet, batchID, "", "T_Records",
				Trade_T_Records[batchID].get(), "", buf, delimiter);
		appendRecord(DataSet, batchID, "", "T_NEW", Trade_T_NEW[batchID].get(),
				"", buf, delimiter);
		appendRecord(DataSet, batchID, "", "T_CanceledTrades",
				Trade_T_CanceledTrades[batchID].get(), "", buf, delimiter);
		appendRecord(DataSet, batchID, "", "T_InvalidCommision",
				Trade_T_InvalidCommision[batchID].get(), "", buf, delimiter);
		appendRecord(DataSet, batchID, "", "T_InvalidCharge",
				Trade_T_InvalidCharge[batchID].get(), "", buf, delimiter);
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

	// the method is obsoleted
	public boolean CheckItForFirstTime(RowDataDTO r, int columnNum, long BatchID) {

		boolean myRet = false;
		try {
			if (MyTradeKeyList[(int) BatchID].containsKey(Integer
					.parseInt(r.fieldValues[columnNum].getValue().toString())) == false) {
				MyTradeKeyList[(int) BatchID].put(Integer
						.parseInt(r.fieldValues[columnNum].getValue()
								.toString()), 0);
				myRet = true;
			}

		} catch (Exception e) {
			System.out.print(e.getMessage());
		}

		return myRet;
	}
}
