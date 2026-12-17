/*******************************************************************************
 * Copyright (c) 2013, bankmark and/or its affiliates. All rights reserved. 
 * bankmark UG PROPRIETARY/CONFIDENTIAL. Use is subject to license terms.
 *
 *
 ******************************************************************************/
package tpc.di;

import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dbSchema.Element;
import pdgf.core.dbSchema.Field;
import pdgf.core.dbSchema.Table;
import pdgf.core.exceptions.ConfigurationException;
import tpc.di.TPC_DI_CONSTANTS.TradeSource.Entrys;

/**
 * Constants for the TPC-DI Generation
 * 
 * @author Michael Frank
 * @version 1.0 Aug 20 2011
 * 
 */
public class TPC_DI_CONSTANTS {

	public static final String TABLE_DAILY_MARKET = "DailyMarket";
	public static final String TABLE_FINWIRE = "FINWIRE";
	public static final String TABLE_FINWIRE_fin = "FINWIRE-fin";
	public static final String TABLE_FINWIRE_sec = "FINWIRE-sec";
	public static final String TABLE_FINWIRE_cmp = "FINWIRE-cmp";
	public static final String TABLE_BATCH_DATE = "BatchDate";

	public static final String TABLE_WatchHistory = "WatchHistory";

	public static final String TABLE_ACCOUNT = "Account";
	public static final String TABLE_ACCOUNT_cdc_flag = "cdc_flag";
	public static final String TABLE_ACCOUNT_cdc_dsn = "cdc_dsn";
	public static final String TABLE_ACCOUNT_ca_id = "ca_id";
	public static final String TABLE_ACCOUNT_ca_b_id = "ca_b_id";
	public static final String TABLE_ACCOUNT_ca_c_id = "ca_c_id";
	public static final String TABLE_ACCOUNT_ca_name = "ca_name";
	public static final String TABLE_ACCOUNT_ca_tax_st = "ca_tax_st";
	public static final String TABLE_ACCOUNT_ca_st_id = "ca_st_id";

	public static final String TABLE_CUSTOMER = "Customer";
	public static final String TABLE_CUSTOMER_cdc_flag = "cdc_flag";
	public static final String TABLE_CUSTOMER_cdc_dsn = "cdc_dsn";
	public static final String TABLE_CUSTOMER_c_id = "c_id";
	public static final String TABLE_CUSTOMER_c_tax_id = "c_tax_id";
	public static final String TABLE_CUSTOMER_c_st_id = "c_st_id";
	public static final String TABLE_CUSTOMER_c_l_name = "c_l_name";
	public static final String TABLE_CUSTOMER_c_f_name = "c_f_name";
	public static final String TABLE_CUSTOMER_c_m_name = "c_m_name";
	public static final String TABLE_CUSTOMER_c_gndr = "c_gndr";
	public static final String TABLE_CUSTOMER_c_tier = "c_tier";
	public static final String TABLE_CUSTOMER_c_dob = "c_dob";
	public static final String TABLE_CUSTOMER_c_adline1 = "c_adline1";
	public static final String TABLE_CUSTOMER_c_adline2 = "c_adline2";
	public static final String TABLE_CUSTOMER_c_zipcode = "c_zipcode";
	public static final String TABLE_CUSTOMER_c_city = "c_city";
	public static final String TABLE_CUSTOMER_c_state_prov = "c_state_prov";
	public static final String TABLE_CUSTOMER_c_ctry = "c_ctry";
	public static final String TABLE_CUSTOMER_c_ctry_1 = "c_ctry_1";
	public static final String TABLE_CUSTOMER_c_area_1 = "c_area_1";
	public static final String TABLE_CUSTOMER_c_local_1 = "c_local_1";
	public static final String TABLE_CUSTOMER_c_ext_1 = "c_ext_1";
	public static final String TABLE_CUSTOMER_c_ctry_2 = "c_ctry_2";
	public static final String TABLE_CUSTOMER_c_area_2 = "c_area_2";
	public static final String TABLE_CUSTOMER_c_local_2 = "c_local_2";
	public static final String TABLE_CUSTOMER_c_ext_2 = "c_ext_2";
	public static final String TABLE_CUSTOMER_c_ctry_3 = "c_ctry_3";
	public static final String TABLE_CUSTOMER_c_area_3 = "c_area_3";
	public static final String TABLE_CUSTOMER_c_local_3 = "c_local_3";
	public static final String TABLE_CUSTOMER_c_ext_3 = "c_ext_3";
	public static final String TABLE_CUSTOMER_c_email_1 = "c_email_1";
	public static final String TABLE_CUSTOMER_c_email_2 = "c_email_2";
	public static final String TABLE_CUSTOMER_c_lcl_tx_id = "c_lcl_tx_id";
	public static final String TABLE_CUSTOMER_c_nat_tx_id = "c_nat_tx_id";

	public static final String TABLE_CUSTOMERMGMT = "CustomerMgmt";
	public static final String TABLE_CustomerMgmtHelper = "CustomerMgmtHelper";
	public static final String TABLE_CustomerMgmtHelper_ActionType = "ActionType";
	public static final String TABLE_CustomerMgmtHelper_ActionTS = "ActionTS";
	public static final String TABLE_TRADE_SOURCE = "TradeSource";

	// New Customer entry (includes also one new account)
	public static final String TABLE_CUSTOMERMGMT_NEW_ENTRY = TPC_DI_CONSTANTS.TABLE_CustomerMgmtHelper
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CustomerMgmtHelper_ActionType
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CustomerMgmtHelper
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CustomerMgmtHelper_ActionTS
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_id
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_tax_id
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_gndr
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_tier
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_dob
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_l_name
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_f_name
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_m_name
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_adline1
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_adline2
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_zipcode
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_city
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_state_prov
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_ctry
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_email_1
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_email_2
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_ctry_1
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_area_1
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_local_1
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_ext_1
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_ctry_2
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_area_2
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_local_2
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_ext_2
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_ctry_3
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_area_3
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_local_3
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_ext_3
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_lcl_tx_id
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_nat_tx_id
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_ACCOUNT
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_ACCOUNT_ca_id
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_ACCOUNT
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_ACCOUNT_ca_tax_st
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_ACCOUNT
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_ACCOUNT_ca_b_id
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_ACCOUNT
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_ACCOUNT_ca_name;

	// Update a customer entry
	public static final String TABLE_CUSTOMERMGMT_UPDCUST_ENTRY = (TPC_DI_CONSTANTS.TABLE_CustomerMgmtHelper
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CustomerMgmtHelper_ActionType
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CustomerMgmtHelper
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CustomerMgmtHelper_ActionTS
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_id
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_tax_id
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_gndr
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_tier
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_dob
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_l_name
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_f_name
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_m_name
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_adline1
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_adline2
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_zipcode
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_city
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_state_prov
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_ctry
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_email_1
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_email_2
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_ctry_1
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_area_1
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_local_1
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_ext_1
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_ctry_2
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_area_2
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_local_2
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_ext_2
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_ctry_3
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_area_3
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_local_3
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_ext_3
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_lcl_tx_id
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER + ":" + TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_nat_tx_id);

	// inactive customer ("DELETE" action)
	public static final String TABLE_CUSTOMERMGMT_INACT_ENTRY = (TPC_DI_CONSTANTS.TABLE_CustomerMgmtHelper
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CustomerMgmtHelper_ActionType
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CustomerMgmtHelper
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CustomerMgmtHelper_ActionTS
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CUSTOMER + ":" + TPC_DI_CONSTANTS.TABLE_CUSTOMER_c_id);

	// new account
	public static final String TABLE_CUSTOMERMGMT_ADDACCT_ENTRY = (TPC_DI_CONSTANTS.TABLE_CustomerMgmtHelper
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CustomerMgmtHelper_ActionType
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CustomerMgmtHelper
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CustomerMgmtHelper_ActionTS
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_ACCOUNT
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_ACCOUNT_ca_c_id
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_ACCOUNT
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_ACCOUNT_ca_id
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_ACCOUNT
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_ACCOUNT_ca_tax_st
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_ACCOUNT
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_ACCOUNT_ca_b_id
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_ACCOUNT + ":" + TPC_DI_CONSTANTS.TABLE_ACCOUNT_ca_name);

	// update account
	public static final String TABLE_CUSTOMERMGMT_UPDACCT_ENTRY = (TPC_DI_CONSTANTS.TABLE_CustomerMgmtHelper
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CustomerMgmtHelper_ActionType
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CustomerMgmtHelper
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CustomerMgmtHelper_ActionTS
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_ACCOUNT
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_ACCOUNT_ca_c_id
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_ACCOUNT
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_ACCOUNT_ca_id
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_ACCOUNT
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_ACCOUNT_ca_tax_st
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_ACCOUNT
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_ACCOUNT_ca_b_id
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_ACCOUNT + ":" + TPC_DI_CONSTANTS.TABLE_ACCOUNT_ca_name);

	// close account
	public static final String TABLE_CUSTOMERMGMT_CLOSEACCT_ENTRY = (TPC_DI_CONSTANTS.TABLE_CustomerMgmtHelper
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CustomerMgmtHelper_ActionType
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_CustomerMgmtHelper
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_CustomerMgmtHelper_ActionTS
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_ACCOUNT
			+ ":"
			+ TPC_DI_CONSTANTS.TABLE_ACCOUNT_ca_c_id
			+ ","
			+ TPC_DI_CONSTANTS.TABLE_ACCOUNT + ":" + TPC_DI_CONSTANTS.TABLE_ACCOUNT_ca_id);

	public enum AUDIT {

		TOTAL_RECORDS_PER_BATCH("TOTAL_RECORDS_PER_BATCH");

		private String name;

		AUDIT(String name) {
			this.name = name;
		}

		@Override
		public String toString() {
			if (name != null)
				return name;

			return name();
		}
	}

	public enum PROPERTY {
		TSUpdateCount("TSUpdateCount"), THistEndDate("THistEndDate"), NUMBER_OF_BATCHES(
				"NUMBER_OF_INCREMENTAL_BATCHES"), FWBeginDate("FWBeginDate"), FWEndDate(
				"FWEndDate"), FWQuarters("FWQuarters"), CMBeginDate(
				"CMBeginDate"), FIRST_BATCH_DATE("FIRST_BATCH_DATE_START"), CMAcctDOBErrPct(
				"CMAcctDOBErrPct"), HRBrokerScale("HRBrokerScale"), PMatchPct(
				"PMatchPct"), CMUpdatesCount("CMUpdatesCount"), DateBeginDate(
				"DateBeginDate"), DateEndDate("DateEndDate"), ONE_QUARTER_IN_MILLISECONDS(
				"ONE_QUARTER_IN_MILLISECONDS");

		private String name;

		PROPERTY(String name) {
			this.name = name;
		}

		public Double get(Element<Element> e) throws XmlException {
			return e.getXMLProperty(name);
		}

		@Override
		public String toString() {
			if (name != null)
				return name;

			return name();
		}
	}

	public static class TradeSource {
		public static final String TABLE_TRADE = "Trade";
		public static final String TABLE_TRADEHISTORY = "TradeHistory";
		public static final String TABLE_HOLDINGHISTORY = "HoldingHistory";
		public static final String TABLE_CASHTRANSACTION = "CashTransaction";
		private static boolean isInitialized = false;

		public enum Fields {
			// fields
			NULLFIELD(""), cdc_flag_insert("cdc_flag_insert"), cdc_flag_update(
					"cdc_flag_update"), cdc_dsn_dts_ct("cdc_dsn_dts_ct"), cdc_dsn_dts(
					"cdc_dsn_dts"), cdc_dsn_dts_cmpt("cdc_dsn_dts_cmpt"), cdc_dsn_dts_sbmt_or_cncl(
					"cdc_dsn_dts_sbmt_or_cncl"), t_id("t_id"), t_is_cash(
					"t_is_cash"), dts("dts"), t_exec_name("t_exec_name"), t_tt_id(
					"t_tt_id"), hh_h_t_id("hh_h_t_id"), t_ca_id("t_ca_id"), t_s_symb(
					"t_s_symb"), t_qty("t_qty"), th_st_id_pndg("th_st_id_pndg"), th_st_id_sbmt_or_cncl(
					"th_st_id_sbmt_or_cncl"), th_dts_sbmt_or_cncl(
					"th_dts_sbmt_or_cncl"), th_st_id_cmpt("th_st_id_cmpt"), th_dts_cmpt(
					"th_dts_cmpt"), hh_before_qty("hh_before_qty"), hh_after_qty(
					"hh_after_qty"), ct_dts("ct_dts"), ct_amt("ct_amt"), ct_name(
					"ct_name"), t_trade_price("t_trade_price"), t_chrg("t_chrg"), t_comm(
					"t_comm"), t_tax("t_tax"), t_bid_price("t_bid_price");

			private String name;
			private Field field;
			public int tradeSourceFieldID;
			private static FieldValueDTO NULLFIELD_fvdo;
			static {
				Field fakeField;
				try {
					fakeField = new Field();
					fakeField.setName("NULLFIELD");
					NULLFIELD_fvdo = fakeField.getNewFieldValueDTO();
				} catch (ConfigurationException e) {
					e.printStackTrace();
				}

			}

			Fields(String name) {
				this.name = name;
			}

			public void setFieldID(int fieldID) {
				this.tradeSourceFieldID = fieldID;
			}

			public int getFieldID() {
				return tradeSourceFieldID;
			}

			public Field getField(int fieldID) {
				return field;
			}

			public String getName() {
				if (name.isEmpty())
					return name();
				return name;
			}

			public String getFieldValue(FieldValueDTO[] fieldValues) {
				if (this == NULLFIELD)
					return name;
				return fieldValues[tradeSourceFieldID].toString();
			}

			public FieldValueDTO getFieldValueDTO(FieldValueDTO[] fieldValues) {
				if (this == NULLFIELD)
					return NULLFIELD_fvdo;
				return fieldValues[tradeSourceFieldID];
			}

			/**
			 * Extracts the fieldID's from the provided table, which must a
			 * TPCDICONSTANTS.TABLE_TRADE_SOURCE table, and links the ID�s to
			 * the enum entrys.
			 * 
			 * @param table
			 *            with name TPCDICONSTANTS.TABLE_TRADE_SOURC
			 */
			public static void initialize(Table table) {
				if (!isInitialized) {
					isInitialized = true;

					if (table == null
							|| !table.getName().equals(TABLE_TRADE_SOURCE)) {
						throw new IllegalArgumentException(
								"Only table with name '"
										+ TABLE_TRADE_SOURCE
										+ "' is allowed. Provided table was: "
										+ (table == null ? "null" : table
												.getName()));
					}
					for (Fields tradeField : Fields.values()) {
						if (tradeField != NULLFIELD) {
							Field f = table.getField(tradeField.name);
							if (f == null) {
								throw new IllegalArgumentException(
										"Field '"
												+ tradeField.getName()
												+ "' is required but does not exist in table '"
												+ TABLE_TRADE_SOURCE + "'");
							}
							tradeField.tradeSourceFieldID = f.getFieldID();
							tradeField.field = f;
						}
					}
				}
			}

		}

		// see tpc.di.output.TradeSourceSpec_v.1.3.txt
		public enum Entrys {
			// Trade table entrys
			ENTRY_1_Trade(new Fields[] { Fields.t_id, Fields.dts,
					Fields.th_st_id_pndg, Fields.t_tt_id, Fields.t_is_cash,
					Fields.t_s_symb, Fields.t_qty, Fields.t_bid_price,
					Fields.t_ca_id, Fields.t_exec_name, Fields.NULLFIELD,
					Fields.NULLFIELD, Fields.NULLFIELD, Fields.NULLFIELD }),

			ENTRY_2_Trade(new Fields[] { Fields.t_id,
					Fields.th_dts_sbmt_or_cncl, Fields.th_st_id_sbmt_or_cncl,
					Fields.t_tt_id, Fields.t_is_cash, Fields.t_s_symb,
					Fields.t_qty, Fields.t_bid_price, Fields.t_ca_id,
					Fields.t_exec_name, Fields.NULLFIELD, Fields.NULLFIELD,
					Fields.NULLFIELD, Fields.NULLFIELD }),

			ENTRY_3_Trade(new Fields[] { Fields.t_id, Fields.th_dts_cmpt,
					Fields.th_st_id_cmpt, Fields.t_tt_id, Fields.t_is_cash,
					Fields.t_s_symb, Fields.t_qty, Fields.t_bid_price,
					Fields.t_ca_id, Fields.t_exec_name, Fields.t_trade_price,
					Fields.t_chrg, Fields.t_comm, Fields.t_tax }),

			ENTRY_1_Trade_INCR(new Fields[] { Fields.cdc_flag_insert,
					Fields.cdc_dsn_dts, Fields.t_id, Fields.dts,
					Fields.th_st_id_pndg, Fields.t_tt_id, Fields.t_is_cash,
					Fields.t_s_symb, Fields.t_qty, Fields.t_bid_price,
					Fields.t_ca_id, Fields.t_exec_name, Fields.NULLFIELD,
					Fields.NULLFIELD, Fields.NULLFIELD, Fields.NULLFIELD }),

			ENTRY_2_Trade_INCR_INSERT(new Fields[] { Fields.cdc_flag_insert,
					Fields.cdc_dsn_dts_sbmt_or_cncl, Fields.t_id,
					Fields.th_dts_sbmt_or_cncl, Fields.th_st_id_sbmt_or_cncl,
					Fields.t_tt_id, Fields.t_is_cash, Fields.t_s_symb,
					Fields.t_qty, Fields.t_bid_price, Fields.t_ca_id,
					Fields.t_exec_name, Fields.NULLFIELD, Fields.NULLFIELD,
					Fields.NULLFIELD, Fields.NULLFIELD }),

			ENTRY_2_Trade_INCR_UPDATE(new Fields[] { Fields.cdc_flag_update,
					Fields.cdc_dsn_dts_sbmt_or_cncl, Fields.t_id,
					Fields.th_dts_sbmt_or_cncl, Fields.th_st_id_sbmt_or_cncl,
					Fields.t_tt_id, Fields.t_is_cash, Fields.t_s_symb,
					Fields.t_qty, Fields.t_bid_price, Fields.t_ca_id,
					Fields.t_exec_name, Fields.NULLFIELD, Fields.NULLFIELD,
					Fields.NULLFIELD, Fields.NULLFIELD }),

			ENTRY_3_Trade_INCR(new Fields[] { Fields.cdc_flag_update,
					Fields.cdc_dsn_dts_cmpt, Fields.t_id, Fields.th_dts_cmpt,
					Fields.th_st_id_cmpt, Fields.t_tt_id, Fields.t_is_cash,
					Fields.t_s_symb, Fields.t_qty, Fields.t_bid_price,
					Fields.t_ca_id, Fields.t_exec_name, Fields.t_trade_price,
					Fields.t_chrg, Fields.t_comm, Fields.t_tax }),

			// Trade history table entrys
			ENTRY_4_TradeHist(new Fields[] { Fields.t_id, Fields.dts,
					Fields.th_st_id_pndg }), ENTRY_5_TradeHist(new Fields[] {
					Fields.t_id, Fields.th_dts_sbmt_or_cncl,
					Fields.th_st_id_sbmt_or_cncl }), ENTRY_6_TradeHist(
					new Fields[] { Fields.t_id, Fields.th_dts_cmpt,
							Fields.th_st_id_cmpt }),

			// HoldingHist table entry
			ENTRY_7_HoldingHist(new Fields[] { Fields.hh_h_t_id, Fields.t_id,
					Fields.hh_before_qty, Fields.hh_after_qty }), ENTRY_7_HoldingHist_INCR(
					new Fields[] { Fields.cdc_flag_insert,
							Fields.cdc_dsn_dts_cmpt, Fields.hh_h_t_id,
							Fields.t_id, Fields.hh_before_qty,
							Fields.hh_after_qty }),

			// CashTransaction table entry
			ENTRY_8_CashTransaction(new Fields[] { Fields.t_ca_id,
					Fields.ct_dts, Fields.ct_amt, Fields.ct_name }), ENTRY_8_CashTransaction_INCR(
					new Fields[] { Fields.cdc_flag_insert,
							Fields.cdc_dsn_dts_ct, Fields.t_ca_id,
							Fields.ct_dts, Fields.ct_amt, Fields.ct_name });

			private Fields[] entryFields;
			private FieldValueDTO[][] entryDTOs;

			Entrys(Fields[] entrys) {
				this.entryFields = entrys;

			}

			public Fields[] getEntryFields() {
				return entryFields;
			}

			public static void initialize(int workers) {
				for (Entrys entry : values()) {
					entry.entryDTOs = new FieldValueDTO[workers][entry.entryFields.length];
				}
			}

			public FieldValueDTO[] getEntryFieldValueDTOs(int threadID) {
				return entryDTOs[threadID];
			}

			@Override
			public String toString() {
				return super.toString();
			}

			public static String generateSwitchTemplate() {
				StringBuilder sb = new StringBuilder();
				for (Entrys e : Entrys.values()) {
					Fields[] fields = e.getEntryFields();
					sb.append("case ").append(e.toString()).append(":\n");
					for (int i = 0; i < fields.length; i++) {
						sb.append("//fvdto[").append(i).append("] //")
								.append(fields[i].getName()).append("\n");
					}
					sb.append("break;\n");

				}
				return sb.toString();
			}
		}
	}

	public static void main(String[] args) {

		System.out.println(Entrys.generateSwitchTemplate());

	}

}
