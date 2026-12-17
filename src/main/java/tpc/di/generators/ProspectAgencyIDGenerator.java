/*******************************************************************************
 * Copyright (c) 2013, bankmark and/or its affiliates. All rights reserved. 
 * bankmark UG PROPRIETARY/CONFIDENTIAL. Use is subject to license terms.
 *
 *
 ******************************************************************************/
package tpc.di.generators;

import pdgf.common.NumberUtils;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.dbSchema.Reference;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;

/**
 * 
 * A very simple ID Generator. As id the current Row number is used. Does not
 * support any Distribution
 * 
 * @author Michael Frank
 * @version 1.0 10.12.2009
 * 
 */
public class ProspectAgencyIDGenerator extends Generator {

	private Reference reference;

	public ProspectAgencyIDGenerator() throws ConfigurationException {
		super("Generates agencyid for prospect");
	}

	@Override
	public synchronized void initialize(int workers)
			throws ConfigurationException, XmlException {
		reference = getReference(0);
		// fieldObject = this.getParentField().getParent().getField(field);
	}

	@Override
	public void nextValue(AbstractPDGFRandom rng, GenerationContext gc,
			FieldValueDTO currentFieldValue) throws Exception {

		// get the generated value of the lastname field
		reference.getReferencedValue(gc.getID(), gc.getUpdateID(), gc,
				currentFieldValue);

		String lastname = currentFieldValue.toString();
		int nameCharsToAppend = Math.min(lastname.length(), 3);
		long id = gc.getID();
		char[] result = new char[NumberUtils.longStringSize(id)
				+ nameCharsToAppend];

		// lastname.getChars(0, nameCharsToAppend, result, 0);
		for (int i = 0; i < nameCharsToAppend; i++) {
			result[i] = lastname.charAt(i);
		}

		NumberUtils.longToChars(id, nameCharsToAppend, result);

		currentFieldValue.setValue(new String(result));
	}

	protected void initStage0_configParsers() throws ConfigurationException {
		setReferencesUsed(1, 1);
	}
}
