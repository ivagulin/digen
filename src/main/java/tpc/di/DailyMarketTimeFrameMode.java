/*******************************************************************************
 * Copyright (c) 2013, BankMark and/or its affiliates. All rights reserved. 
 * BankMark PROPRIETARY/CONFIDENTIAL. Use is subject to license terms.
 *
 *
 ******************************************************************************/
package tpc.di;

import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.UpdateBlackBox;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.dataGenerator.beans.Update;
import pdgf.core.dbSchema.Table;
import pdgf.generator.ReferenceGenerator;
import pdgf.generator.ReferenceGenerator.TimeFrameMode;
import pdgf.plugin.AbstractPDGFRandom;


/**
 * @author Michael Frank (michael.frank@bankmark.de) 
 * @version 1.0 21.08.2013
 */
public  class DailyMarketTimeFrameMode extends TimeFrameMode {


	private int offset;
	private int maxUpdateID;
	private int parentFieldID;
	private boolean refTableIsUpdateTable;
	private DailyMarketBlackBox dailyMarktUpdateBlackBox;

	public DailyMarketTimeFrameMode() {
		super("DailyMarket-FinWireSecMapping");

	}

	@Override
	public void initialize(ReferenceGenerator parent) throws XmlException {
		offset = parent.getUpdateIDOffset();
		maxUpdateID = parent.getReferenceTableLastUpdateID();
		parentFieldID = parent.getParentFieldID();

		refTableIsUpdateTable = parent.isRefTableIsUpdateTable();

		UpdateBlackBox ubb = parent.getParentField().getParent()
				.getUpdateBlackBox();
		
		if(offset!=0){
			parent.error("Reference mode" + getName() + " does not support '" + ReferenceGenerator.NODE_PARSER_updateIDOffset +"' feature. Please remove this.");
		}
		if (ubb instanceof DailyMarketBlackBox) {
			dailyMarktUpdateBlackBox=((DailyMarketBlackBox) ubb);
		} else {
			parent.error(DailyMarketTimeFrameMode.class
					+ " is only available with Tables using the "
					+ Table.NODE_PARSER_updateBB + " '"
					+ DailyMarketBlackBox.class.getName() + "' ");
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


		return  getRelativeUpdateID(currentUpdateID);

	
	}
	
	private int getRelativeUpdateID(int currentUpdateID) {
		//Obey updateIDOffset feature
		return offset
				+dailyMarktUpdateBlackBox.getFinwireUpdateIDForDMUpdateID(currentUpdateID);
	}


}