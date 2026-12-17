/*******************************************************************************
 * Copyright (c) 2013, bankmark and/or its affiliates. All rights reserved. 
 * bankmark UG PROPRIETARY/CONFIDENTIAL. Use is subject to license terms.
 *
 *
 ******************************************************************************/
package tpc.di.generators;

import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.generator.DateTimeGenerator;
import pdgf.util.Constants;
import pdgf.util.caching.SpreadGeneratorCache.CacheOverflowException;

/**
 * Generates date between startdate and enddate
 * 
 * @author Manuel Danisch
 * @version 1.0 08.06.2010
 * 
 */
public class DailyMarketPTSGenerator extends DateTimeGenerator {

	public DailyMarketPTSGenerator() throws ConfigurationException {
		super("Generates PTS timestamps per day for DailyMarket");
	}

	@Override
	protected void updateTimeSpread(int updateID, GenerationContext gc)
			throws XmlException, CacheOverflowException {
		super.updateTimeSpread(updateID, gc);
		currentOffset = startDate + updateID * Constants.ONE_DAY_IN_ms;
	}

	protected void initStage0_configParsers() throws ConfigurationException {
		super.initStage0_configParsers();
		setDistributionRequired(false);
	}

}
