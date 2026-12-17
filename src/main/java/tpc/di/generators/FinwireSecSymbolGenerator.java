/*******************************************************************************
 * Copyright (c) 2013, bankmark and/or its affiliates. All rights reserved. 
 * bankmark UG PROPRIETARY/CONFIDENTIAL. Use is subject to license terms.
 *
 *
 ******************************************************************************/
package tpc.di.generators;

import org.apache.log4j.Logger;

import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.UpdateBlackBox;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.dbSchema.Reference;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;
import tpc.di.TPC_DI_CONSTANTS;
import tpc.di.WatchHistoryBlackBox.WatchHistoryUpdate;

/**
 * 
 * Generates w_s_symb
 * 
 * @author Michael Frank
 * @version 1.0 March 09 2012
 * 
 */
public class FinwireSecSymbolGenerator extends Generator {
	private static final Logger log = Logger
			.getLogger(FinwireSecSymbolGenerator.class);
	private int lastFinwireSecUpdateID;
	private UpdateBlackBox finWireSecUBB;
	private Reference finSecSymbolReference;
	private long maxIDFinwireSec;

	public FinwireSecSymbolGenerator() throws ConfigurationException {
		super("Simple Security symbol generator.");
	}

	public void initialize(int workers) throws ConfigurationException,
			XmlException {

		String parentTableName = this.getParentField().getParent().getName();
		if (!parentTableName.equals(TPC_DI_CONSTANTS.TABLE_WatchHistory)) {

			error("This Generator plugin can only be used in one of the following tables: "
					+ TPC_DI_CONSTANTS.TABLE_ACCOUNT
					+ ", "
					+ TPC_DI_CONSTANTS.TABLE_CUSTOMER
					+ ", "
					+ TPC_DI_CONSTANTS.TABLE_WatchHistory);
		}
		finSecSymbolReference = getReference(0);
		finWireSecUBB = finSecSymbolReference.getRefTable().getUpdateBlackBox();
		lastFinwireSecUpdateID = finSecSymbolReference.getRefTable()
				.getUpdateBlackBox().getLastUpdateID();
		maxIDFinwireSec = finWireSecUBB.getMaxID(lastFinwireSecUpdateID);

	}

	public void nextValue(AbstractPDGFRandom rng, GenerationContext gc,
			FieldValueDTO currentFieldValue) throws Exception {
		long secID = ((WatchHistoryUpdate) gc.getUpdate()).getSecurityID();

		if(secID>maxIDFinwireSec){
			error("Security ID '"+secID +"' is to big and does not exist in Table '" + finSecSymbolReference.getRefTableName() + "'. Max valid id: " + maxIDFinwireSec);
		}
		finSecSymbolReference.getReferencedValue(secID,
				finWireSecUBB.getNewInWhichUpdateID(secID), gc,
				currentFieldValue);
	//	currentFieldValue.setValue(secID + ":" + finWireSecUBB.getNewInWhichUpdateID(secID) +":0" +":"+currentFieldValue);

	}

	protected void initStage0_configParsers() throws ConfigurationException {
		setReferencesUsed(1, 1);
	}
}
