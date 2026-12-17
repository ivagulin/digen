/*******************************************************************************
 * Copyright (c) 2013, bankmark and/or its affiliates. All rights reserved. 
 * bankmark UG PROPRIETARY/CONFIDENTIAL. Use is subject to license terms.
 *
 *
 ******************************************************************************/
package tpc.di.generators;

import pdgf.common.NumberUtils;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.UpdateBlackBox;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.dataGenerator.seeding.SeedingStrategy;
import pdgf.core.dbSchema.Reference;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.BooleanParser;
import pdgf.generator.DefaultReferenceGenerator;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.util.math.BijectivePermutation;

/**
 * Permutation reference generator
 * @author Michael Frank
 * @author Manuel Danisch
 * @version 1.1 Dec 08 2011
 * 
 */
public class ProspectPermutationReferenceGenerator extends
		DefaultReferenceGenerator {

	private static final String NODE_PARSER_overrideBoundsCheck = "overrideBoundsCheck";
	private boolean boundsCheckEnabled = true;
	private BijectivePermutation histPermutation = null;
	private BijectivePermutation incrPermutation = null;
	private long permutationSeed = NumberUtils.LONG_NOT_SET;
	private Reference reference = null;

	private AbstractPDGFRandom permutationRNG;
	private UpdateBlackBox refUpdateBB;

	private int lastRealUpdateID = -1, lastOffsettedUpdateID = -1;
	private long historicalSize, incrementalSize, numberOfHistoricalMatches,
			numberOfIncrementalMatches;
	private double P_MATCH_PCT;
	private int CMUpdatesCount;

	public ProspectPermutationReferenceGenerator()
			throws ConfigurationException {
		super();
	}

	public void initialize(int workers) throws ConfigurationException,
			XmlException {
		super.initialize(workers);
		SeedingStrategy seedStrat = this.getProject().getSeedingStrategy();
		permutationSeed = seedStrat.getTableSeed(this.getParentField()
				.getParent().getTableID());

		permutationRNG = getNewElementRng(permutationSeed);
		reference = super.getReference();
		refUpdateBB = reference.getRefTable().getUpdateBlackBox();

		P_MATCH_PCT = getProject().getXMLProperty("PMatchPct");
		CMUpdatesCount = (int) getProject().getXMLProperty("CMUpdatesCount");
		historicalSize = getParentField().getParent().getSize();
		incrementalSize = getParentField().getParent().getUpdateBlackBox()
				.getNewIDsCountInUpdate(1);
		numberOfHistoricalMatches = (long) Math.floor((double) historicalSize
				* P_MATCH_PCT);
		numberOfIncrementalMatches = (long) Math.floor((double) incrementalSize
				* P_MATCH_PCT);
		histPermutation = BijectivePermutation.newInstance(historicalSize,
				permutationRNG);
		incrPermutation = BijectivePermutation.newInstance(incrementalSize,
				permutationRNG);
	}

	public void nextValue(AbstractPDGFRandom rng, GenerationContext gc,
			FieldValueDTO currentFieldValue) throws Exception {

		super.nextValue(rng, gc, currentFieldValue);
		
		long referencedIDToUse = getLastValueCache().getLastRandomID();
		if (referencedIDToUse == -1) {
			runSubGeneratorIfPresent(0, rng, gc, currentFieldValue);
		}
	}

	/**
	 * returns a row number between [1 ,rowsPrimTable]
	 * 
	 * @param rng
	 * @param generationContext
	 * @param idsPrimTable
	 * @return
	 * @throws XmlException
	 */
	@Override
	protected long getRandomIDForReference(AbstractPDGFRandom rng,
			GenerationContext generationContext, int updateID)
			throws XmlException {

		if (updateID != lastOffsettedUpdateID) {
			lastOffsettedUpdateID = updateID;
			lastRealUpdateID = updateID - CMUpdatesCount;

			/*
			 * System.out.println("Existing customer IDs in update " +
			 * lastRealUpdateID + ": " +
			 * refUpdateBB.getExistingIDsCount(lastOffsettedUpdateID) +
			 * ", #lines Prospect historical: " + historicalSize +
			 * ", #lines Prospect per update: " + incrementalSize +
			 * ", numberOfHistoricalMatches: " + numberOfHistoricalMatches +
			 * ", numberOfIncrementalMatches: " + numberOfIncrementalMatches +
			 * ", total number of matches in update " + lastRealUpdateID + ": "
			 * + (numberOfHistoricalMatches + lastRealUpdateID
			 * numberOfIncrementalMatches));
			 */

			if (boundsCheckEnabled) {
				if (lastRealUpdateID == 0
						&& numberOfHistoricalMatches >= refUpdateBB
								.getExistingIDsCount(lastOffsettedUpdateID)) {
					error("Permutation exhausted!. The source table has not enought unique ID's to do a sampling without replacement. To override this check add a <"
							+ NODE_PARSER_overrideBoundsCheck
							+ ">true</"
							+ NODE_PARSER_overrideBoundsCheck
							+ "> node. CurRow: "
							+ generationContext.getCurRow()
							+ " refTable: "
							+ reference.getRefTable().getName()
							+ " refTableExistingID's: "
							+ refUpdateBB
									.getExistingIDsCount(lastOffsettedUpdateID)
							+ " numberOfMatches: "
							+ numberOfHistoricalMatches
							+ " updateID: " + lastRealUpdateID);
				} else if (numberOfHistoricalMatches + lastRealUpdateID
						* numberOfIncrementalMatches >= refUpdateBB
							.getExistingIDsCount(lastOffsettedUpdateID)) {
					error("Permutation exhausted!. The source table has not enought unique ID's to do a sampling without replacement.\n\nSolution suggestion(s): To override this check add a <"
							+ NODE_PARSER_overrideBoundsCheck
							+ ">true</"
							+ NODE_PARSER_overrideBoundsCheck
							+ "> node. This will eliminate this warning but will cause dupplicates.\nDebug info: CurRow: "
							+ generationContext.getCurRow()
							+ " refTable: "
							+ reference.getRefTable().getName()
							+ " refTableExistingID's: "
							+ refUpdateBB
									.getExistingIDsCount(lastOffsettedUpdateID)
							+ " numberOfMatches: "
							+ (numberOfHistoricalMatches + lastRealUpdateID
									* numberOfIncrementalMatches)
							+ " updateID: " + lastRealUpdateID);
				}
			}
		}

		// we have to go over the IDs (not rows) because we have to ignore
		// deleted IDs if we get one
		long currentID = generationContext.getID();
		long permutatedID = NumberUtils.LONG_NOT_SET;

		if (currentID < historicalSize) {
			permutatedID = histPermutation.getPermutation(currentID);
			if (permutatedID < numberOfHistoricalMatches) {
				return refUpdateBB.getExistingID(permutatedID,
						lastOffsettedUpdateID);
			} else {
				return -1;
			}
		} else {
			for (int i = 1; i <= lastRealUpdateID; i++) {
				if (currentID < historicalSize + i * incrementalSize) {
					long offsetID = currentID - historicalSize - (i - 1)
							* incrementalSize;
					permutatedID = incrPermutation.getPermutation(offsetID);
					if (permutatedID < numberOfIncrementalMatches) {
						return refUpdateBB.getExistingID(
								numberOfHistoricalMatches + (i - 1)
										* numberOfIncrementalMatches
										+ permutatedID, lastOffsettedUpdateID);
					} else {
						return -1;
					}
				}
			}
		}
		// this return should be not reached, just for java code checking
		return -1;
	}

	@Override
	protected void initStage0_configParsers() throws ConfigurationException {
		super.initStage0_configParsers();

		addNodeParser(new BooleanParser(
				false,
				true,
				NODE_PARSER_overrideBoundsCheck,
				"disables check, if to much unique samples are requeste form this permuation based reference generator. If the permuations 'wraps' an error is thrown.",
				this) {
			@Override
			public void retrieveParsedValues(boolean value) throws XmlException,
					ConfigurationException {
				boundsCheckEnabled = value;
			}
		});

		setSubGeneratorsUsed(0, 1);
	}
}
