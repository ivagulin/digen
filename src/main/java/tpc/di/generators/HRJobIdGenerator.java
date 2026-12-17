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
import pdgf.core.dataGenerator.seeding.SeedingStrategy;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;
import pdgf.util.io.generator.IntWriteable;
import pdgf.util.math.BijectivePermutation;
import tpc.di.TPC_DI_CONSTANTS;

/**
 * TPC-DI job id generator for Field "employeejobcode" in Table "HR"
 * 
 * @author Michael Frank, Manuel Danisch
 * @version 1.0 June 24 2011
 */
public class HRJobIdGenerator extends Generator {

	public static final int BROKER_JOB_ID = 314;
	private static final int[] jobIDs = { BROKER_JOB_ID, 647, 47, 364, 48, 393,
			266, 534, 658, 262 };
	private final IntWriteable value = new IntWriteable();

	private double brokerScale;
	private long tableSize, numberOfBrokers, numberOfOthers;
	private BijectivePermutation permutation = null;
	private long permuationSeed = NumberUtils.LONG_NOT_SET;

	public HRJobIdGenerator() throws ConfigurationException {
		super(
				"This generator generates a jobID for the TPC-DI benchmark for Field \"employeejobcode\" in Table \"HR\"");
	}

	@Override
	public void initialize(int workers) throws ConfigurationException,
			XmlException {
		// Assume parent is normal historical table;
		if (this.getParentField().getParent().isIncrementalUpdate()) {
			error("Parrent table must NOT be an incremental update table. This generator does not work with incremental tables.");
		}
		tableSize = getParentField().getParent().getSize();
		brokerScale = TPC_DI_CONSTANTS.PROPERTY.HRBrokerScale.get(this);
		numberOfBrokers = (long) Math.floor(tableSize * brokerScale);

		numberOfOthers = (tableSize - numberOfBrokers) / (jobIDs.length - 1)
				+ 1;
		SeedingStrategy seedStrat = this.getProject().getSeedingStrategy();
		permuationSeed = seedStrat.getTableSeed(this.getParentField()
				.getParent().getTableID());
		permutation = BijectivePermutation.newInstance(tableSize,
				getNewElementRng(permuationSeed));
	}

	public void nextValue(AbstractPDGFRandom rng, GenerationContext gc,
			FieldValueDTO currentFieldValue) {

		long virtualID = permutation.getPermutation(gc.getID());
		if (virtualID < numberOfBrokers) {
			currentFieldValue.setBothValues(value.setValue(BROKER_JOB_ID));
		} else {
			currentFieldValue
					.setBothValues(value.setValue(jobIDs[(int) ((virtualID - numberOfBrokers) / numberOfOthers) + 1]));
		}
	}

	public long getPermutationSeed() {
		if (permuationSeed == NumberUtils.LONG_NOT_SET)
			throw new IllegalStateException(
					"permutation seed not available till initialization stage 8 has passed. This value will be available after this class was successfully initialized.");
		return permuationSeed;
	}

	public BijectivePermutation getBrokerPermutation() {
		if (permutation == null)
			throw new IllegalStateException(
					"permutation not available till initialization stage 8 has passed. This value will be available after this class was successfully initialized.");
		return permutation;
	}

	public long getRandomBrokerID(AbstractPDGFRandom rng) {
		return permutation
				.getInversePermutation((long) (rng.nextDouble() * numberOfBrokers));
	}

	@Override
	protected void initStage0_configParsers() throws ConfigurationException {
	}
}
