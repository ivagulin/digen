/*******************************************************************************
 * Copyright (c) 2013, BankMark and/or its affiliates. All rights reserved. 
 * BankMark PROPRIETARY/CONFIDENTIAL. Use is subject to license terms.
 *
 *
 ******************************************************************************/
package tpc.di.generators;

import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.UpdateBlackBox;
import pdgf.core.dataGenerator.UpdateBlackBox.ACTION;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;
import pdgf.util.io.generator.LongWriteable;

/**
 * @author Michael Frank (michael.frank@bankmark.de) 
 * @version 1.0 08.10.2013
 */
public class GlobalRowIDOfInsertGenerator extends Generator {

	private UpdateBlackBox ubb;
	private LongWriteable value = new LongWriteable();

	public GlobalRowIDOfInsertGenerator() throws ConfigurationException {
		super("calculates the global row number where this id was inserted");
	}

	@Override
	public void nextValue(AbstractPDGFRandom rng, GenerationContext gc,
			FieldValueDTO currentFieldValue) throws Exception {
		long globalRowID;
		if (gc.getUpdate().getAction() == ACTION.ACTION_NEW) {
			globalRowID = gc.getUpdate().getGlobalRowID();
		} else {

			long id = gc.getUpdate().getId();
			int updateID = ubb.getNewInWhichUpdateID(id);
			long rowsTillPreviousUpdate;
			if (updateID > 0) {
				rowsTillPreviousUpdate = ubb.getMaxRowID(updateID - 1) + 1;
			} else {
				rowsTillPreviousUpdate = 0;
			}
			long rowID = ubb.getRowID(id, updateID, ACTION.ACTION_NEW);
			globalRowID = rowsTillPreviousUpdate + rowID;
		}
		// if(gc.getCurRow()!=rowID){
		// throw new
		// RuntimeException("UBB RowIDProvider (row:"+rowID+") reports different row then GenerationContext.getCurRow(): "
		// + gc.getCurRow());
		// }
		currentFieldValue.setBothValues(value.setValue(globalRowID));

	}

	@Override
	protected void initStage0_configParsers() throws ConfigurationException {

	}

	@Override
	public void initialize(int workers) throws ConfigurationException,
			XmlException {
		ubb = getParentField().getParent().getUpdateBlackBox();

	}

}
