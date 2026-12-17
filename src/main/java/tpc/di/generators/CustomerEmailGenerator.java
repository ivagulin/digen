/*******************************************************************************
 * Copyright (c) 2013, bankmark and/or its affiliates. All rights reserved. 
 * bankmark UG PROPRIETARY/CONFIDENTIAL. Use is subject to license terms.
 *
 *
 ******************************************************************************/
package tpc.di.generators;

import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.dbSchema.Reference;
import pdgf.core.dbSchema.ReferenceIMPL;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;

/**
 * 
 * A very simple ID Generator. As id the current Row number is used. Does not
 * support any Distribution
 * 
 * @author Manuel Danisch
 * @version 1.0 27.05.2011
 * 
 */
public class CustomerEmailGenerator extends Generator {

	private static final String c_l_name = "c_l_name";
	private static final String c_f_name = "c_f_name";
	private static final String c_m_name = "c_m_name";

	private Reference l_name, f_name, m_name;

	public CustomerEmailGenerator() throws ConfigurationException {
		super("Generates Mail adresses from the name fields");
	}

	public void initialize(int workers) throws ConfigurationException,
			XmlException {

		l_name = getReference(c_l_name);
		f_name = getReference(c_f_name);
		m_name = getReference(c_m_name);
		if (l_name == null) {
			error("Reference with id " + c_l_name + " is missing. Expected: <"
					+ ReferenceIMPL.NODE_PARSER_reference + " "
					+ ATTRIBUTE_PARSER_ID + "=\"" + c_l_name + "\">");
		}
		if (f_name == null) {
			error("Reference with id " + f_name + " is missing. Expected: <"
					+ ReferenceIMPL.NODE_PARSER_reference + " "
					+ ATTRIBUTE_PARSER_ID + "=\"" + f_name + "\">");
		}
		if (m_name == null) {
			error("Reference with id " + m_name + " is missing. Expected: <"
					+ ReferenceIMPL.NODE_PARSER_reference + " "
					+ ATTRIBUTE_PARSER_ID + "=\"" + m_name + "\">");
		}
	}

	@Override
	public void nextValue(AbstractPDGFRandom rng, GenerationContext gc,
			FieldValueDTO currentFieldValue) throws Exception {

		StringBuilder mailadress = new StringBuilder();

		final long gcID = gc.getID();
		final int gcUpID = gc.getUpdateID();

		// f_name
		mailadress.append(f_name.getReferencedValue(gcID, gcUpID, gc)
				.toString());
		mailadress.append('.');

		// m_name
		String currentValue = m_name.getReferencedValue(gcID, gcUpID, gc)
				.toString();
		mailadress.append(currentValue);
		if (!currentValue.isEmpty())
			mailadress.append('.');

		// l_name
		mailadress.append(l_name.getReferencedValue(gcID, gcUpID, gc)
				.toString());

		mailadress.append('@');
		mailadress.append(getFile().getLine(
				(int) getRandomSample(0, getFile().getLineCount() - 1, rng)));
		// set next value result
		currentFieldValue.setValue(mailadress.toString());
	}

	protected void initStage0_configParsers() throws ConfigurationException {
		setFilesRequired(1);
		setReferencesUsed(3, 3);

	}

}
