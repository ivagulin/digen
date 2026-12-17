/*******************************************************************************
 * Copyright (c) 2013, bankmark and/or its affiliates. All rights reserved. 
 * bankmark UG PROPRIETARY/CONFIDENTIAL. Use is subject to license terms.
 *
 *
 ******************************************************************************/
package tpc.di.generators;

import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.UpdateBlackBox.ACTION;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.exceptions.GenerationException;
import pdgf.generator.ProbabilityGenerator;
import pdgf.plugin.AbstractPDGFRandom;

/**
 * Takes the output of one generator, evaluates it and exchanges the value with
 * the output of another generator
 * 
 * @author Manuel Danisch
 * @version 1.0 27.05.2011
 * 
 */
public class TradeSourceTradeTypeGenerator extends ProbabilityGenerator {

	private final int TLB_INDEX = 0;
	private final int TLS_INDEX = 1;
	private final int TMB_INDEX = 2;
	private final int TMS_INDEX = 3;
	private double buyProbability, sellProbability;

	public TradeSourceTradeTypeGenerator() throws ConfigurationException {
		super();
	}

	@Override
	public synchronized void initialize(int workers)
			throws ConfigurationException, XmlException {
		super.initialize(workers);
		buyProbability =getProbability(TLB_INDEX) + getProbability(TMB_INDEX);
		sellProbability = getProbability(TLS_INDEX) + getProbability(TMS_INDEX);
	}

	

	@Override
	public void nextValue(AbstractPDGFRandom rng, GenerationContext gc,
			FieldValueDTO currentFieldValue) throws Exception {

		double randomValue = rng.nextDouble();
		double scaledRandomValue = 0d;
		int targetIndex;

		final ACTION action = gc.getUpdate().getAction();
		switch (action) {
		// new entries are buys
		case ACTION_NEW:
			scaledRandomValue = randomValue * buyProbability;
			if (scaledRandomValue < getProbability(TLB_INDEX)) {
				targetIndex = TLB_INDEX;
			} else {
				targetIndex = TMB_INDEX;
			}
			break;
		// deleted entries are sells
		case ACTION_DELETE:
			scaledRandomValue = randomValue * sellProbability;
			if (scaledRandomValue < getProbability(TLS_INDEX)) {
				targetIndex = TLS_INDEX;
			} else {
				targetIndex = TMS_INDEX;
			}
			break;
		case ACTION_CHANGE:
		case IN_FUTURE:
		case NOT_AFFECTED:
			throw new GenerationException("Action not supported:"  +action);
		default:
			throw missingSwitchCaseException(action);
		}

		subGenerators[targetIndex].nextValue(rng, gc, currentFieldValue);

		// store the current array index in the cache, if another
		// ProbabilityGenerator wants to choose the same generator
		localLVC.setReferenceIDs(subGeneratorGenCaches[targetIndex]);
		localLVC.setLastProbabilityChoice(targetIndex);
	}

	private GenerationException missingSwitchCaseException(final ACTION action) {
		return new GenerationException(
				"Developer exception! Not handled update ACTION enum switch case. check UpdateBlackBox.ACTION enum for new values. : " + action);
	}
}
