/*******************************************************************************
 * Copyright (c) 2013, bankmark and/or its affiliates. All rights reserved. 
 * bankmark UG PROPRIETARY/CONFIDENTIAL. Use is subject to license terms.
 *
 *
 ******************************************************************************/
package tpc.di.generators;

import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.generator.ReferenceGenerator;
import pdgf.plugin.AbstractPDGFRandom;

/**
 * Permutation reference generator
 * 
 * @author Manuel Danisch
 * @version 1.1 Dec 08 2011
 * 
 */
public class ProspectReferenceGenerator extends
		ReferenceGenerator {
	private static final boolean DEBUG = false;
	
	

	public ProspectReferenceGenerator()
			throws ConfigurationException {
		super();
	}

	

	public void nextValue(AbstractPDGFRandom rng, GenerationContext gc,
			FieldValueDTO currentFieldValue) throws Exception {

		super.nextValue(rng, gc, currentFieldValue);
		boolean isValidCustomer = getLastValueCache().getLastRandomID()!=-1;
		
		if (DEBUG) {
			currentFieldValue.setValue(currentFieldValue.getValue()
					+ " LVC{ choosenID: "
					+ getLastValueCache().getLastRandomID()
					+ " choosenUpdateID: "
					+ getLastValueCache().getLastRandomUpdateID() + "}");
		}
		
		currentFieldValue.setPlainValue(isValidCustomer);
	}
}
