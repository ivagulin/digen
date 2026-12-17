/*******************************************************************************
 * Copyright (c) 2013, BankMark and/or its affiliates. All rights reserved. 
 * BankMark PROPRIETARY/CONFIDENTIAL. Use is subject to license terms.
 *
 *
 ******************************************************************************/
package tpc.di.generators;

import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.UpdateBlackBox;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.dataGenerator.beans.Update;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;

/**
 * @author Michael Frank (michael.frank@bankmark.de) 
 * @version 1.0 08.10.2013
 */
public class UBBgetRowIDValidationGenerator extends Generator {

	private UpdateBlackBox ubb;

	public UBBgetRowIDValidationGenerator() throws ConfigurationException {
		super("foo");
	}

	@Override
	public void nextValue(AbstractPDGFRandom rng, GenerationContext gc,
			FieldValueDTO currentFieldValue) throws Exception {
		final Update u = gc.getUpdate();
		long rowID = ubb.getRowID(u.getId(), u.getUpdateID(), u.getAction());
		if (gc.getCurRow() != rowID) {
			throw new RuntimeException(
					"UBB RowIDProvider (row:"
							+ rowID
							+ ") reports different row then GenerationContext.getCurRow(): "
							+ gc.getCurRow());
		}
		currentFieldValue.setBothValues(rowID);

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
