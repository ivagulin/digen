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
import pdgf.core.dbSchema.Element;
import pdgf.core.dbSchema.Reference;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;
import pdgf.util.StaticHelper;
import pdgf.util.io.generator.LongWriteable;

/**
 * 
 * @author Michael Frank
 * @version 1.0 08.06.2010
 */
public class RandomBrokerGenerator extends Generator {
	private Reference reference;
	private HRJobIdGenerator foreignGenerator;
	private final LongWriteable value = new LongWriteable();

	public RandomBrokerGenerator() throws ConfigurationException {
		super("This generator generates a jobID.");
	}

	@Override
	public void initialize(int workers) throws ConfigurationException,
			XmlException {

		reference = getReference(0);
		Element e = StaticHelper.getElementByID(reference.getRefField(),
				"HRJobIdGenerator");
		if (e instanceof HRJobIdGenerator) {
			foreignGenerator = (HRJobIdGenerator) e;
		} else {
			error(HRJobIdGenerator.class.getName()
					+ " not found. This Generator requires a reference to a field containing a generator of type '"
					+ HRJobIdGenerator.class.getName()
					+ "' with the Attribute id=\"TPCDIHRJobIdGenerator\". Example: <generator name=\""
					+ HRJobIdGenerator.class.getName()
					+ "\" id=\"TPCDIHRJobIdGenerator\">");
		}
	}

	public void nextValue(AbstractPDGFRandom rng, GenerationContext gc,
			FieldValueDTO currentFieldValue) throws Exception {

		long brokerID;
		Object generatedValue;

		// just get a random broker id by permutation wont do it, as the JobID
		// Generator may be behind a MetaGenerator like the NullGenerator. If
		// this is the case, the JobCode of an JobID may be NULL. so we have to
		// check for this by generating a reference to the picked ID and see if
		// it really is an ID with an valid jobcode. (A simple inctanceof Number
		// will do it in this case, as it fails for string and null values)
		do {
			brokerID = foreignGenerator.getRandomBrokerID(rng);
			generatedValue = reference.getReferencedValue(brokerID, 0, gc)
					.getPlainValue();
		} while (!(generatedValue instanceof Number));

		currentFieldValue.setValue(value.setValue(brokerID));
	}

	@Override
	protected void initStage0_configParsers() throws ConfigurationException {
		setReferencesUsed(1, 1);
	}
}
