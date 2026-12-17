/*******************************************************************************
 * Copyright (c) 2013, bankmark and/or its affiliates. All rights reserved. 
 * bankmark UG PROPRIETARY/CONFIDENTIAL. Use is subject to license terms.
 *
 *
 ******************************************************************************/
package tpc.di.generators;

import org.apache.log4j.Logger;

import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.BooleanParser;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;
import tpc.di.CustomerAccountBlackBox.CustomerAccountUpdate;
import tpc.di.TPC_DI_CONSTANTS;
import tpc.di.WatchHistoryBlackBox.WatchHistoryUpdate;

/**
 * 
 * Generates c_ID, w_c_id and ca_c_id. support any Distribution
 * 
 * @author Michael Frank
 * @version 1.0 Aug 31 2011
 * 
 */
public class CustomerIdGenerator extends Generator {
	private static final Logger log = Logger
			.getLogger(CustomerIdGenerator.class);

	private static final short PARENT_CUSTOMER = 0;
	private static final short PARENT_ACCOUNT = 1;
	private static final short PARENT_WATCHHISTORY = 2;
	private short parent = -1;
	private boolean debug;

	public CustomerIdGenerator() throws ConfigurationException {
		super(
				"Simple Customer ID generator. ID equals gc.getID() plus last id of customerMgmt table");
	}

	public void initialize(int workers) throws ConfigurationException,
			XmlException {

		String parentTableName = this.getParentField().getParent().getName();
		if (parentTableName.equals(TPC_DI_CONSTANTS.TABLE_ACCOUNT)) {
			parent = PARENT_ACCOUNT;
		} else if (parentTableName.equals(TPC_DI_CONSTANTS.TABLE_CUSTOMER)) {
			parent = PARENT_CUSTOMER;
		} else if (parentTableName.equals(TPC_DI_CONSTANTS.TABLE_WatchHistory)) {
			parent = PARENT_WATCHHISTORY;
		} else {
			error("This Generator plugin can only be used in one of the following tables: "
					+ TPC_DI_CONSTANTS.TABLE_ACCOUNT
					+ ", "
					+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
					+ ", "
					+ TPC_DI_CONSTANTS.TABLE_WatchHistory);
		}

	}

	public void nextValue(AbstractPDGFRandom rng, GenerationContext gc,
			FieldValueDTO currentFieldValue) throws XmlException {

		switch (parent) {
		case PARENT_CUSTOMER:
			currentFieldValue.setValue(gc.getID());
			break;

		case PARENT_ACCOUNT:
			currentFieldValue.setValue(((CustomerAccountUpdate) gc.getUpdate())
					.getCustomerID());
			if (((Number) currentFieldValue.getValue()).longValue() < 0) {
				error("Customer ID <0: " + currentFieldValue.getValue());
			}
			break;
		case PARENT_WATCHHISTORY:
			if (debug) {
				long cid = ((WatchHistoryUpdate) gc.getUpdate())
						.getCustomerID();
				currentFieldValue.setBothValues(
						gc.getUpdate().toString() + cid, cid);
				break;
			}
			currentFieldValue.setBothValues(((WatchHistoryUpdate) gc
					.getUpdate()).getCustomerID());
			break;

		default:
			error("Developer Exception. Unkown switch case '" + parent + "'");
		}

	}

	protected void initStage0_configParsers() throws ConfigurationException {
		addAttrParser(new BooleanParser(false, true, "debug", "debug", this) {

			@Override
			public void retrieveParsedValues(boolean theParsedValue)
					throws XmlException, ConfigurationException {
				debug = theParsedValue;

			}
		});
	}
}
