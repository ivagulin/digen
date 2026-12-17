/*******************************************************************************
 * Copyright (c) 2013, bankmark and/or its affiliates. All rights reserved. 
 * bankmark UG PROPRIETARY/CONFIDENTIAL. Use is subject to license terms.
 *
 *
 ******************************************************************************/
package tpc.di.generators;

import java.text.ParseException;
import java.text.SimpleDateFormat;

import org.w3c.dom.Node;

import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.dbSchema.Field;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.AbstractParser;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;
import pdgf.util.Constants;
import pdgf.util.io.generator.DateFormaterWriteable;

/**
 * Generates date between startdate and enddate
 * 
 * @author Michael Frank
 * @version 1.4 Jun 24 2011
 * 
 */
public class FoundingDateGenerator extends Generator {
	public final String NODE_PARSER_start = "startDate";
	public final String NODE_PARSER_end = "endDate";
	public final String NODE_PARSER_format = "format";

	private SimpleDateFormat df = new SimpleDateFormat(
			Constants.DATETIME_FORMAT_DEFAULT, Constants.DEFAULT_LOCALE);
	private DateFormaterWriteable dfValue = DateFormaterWriteable
			.getDateFormater(df);

	private long startDate = 0l;
	private long endDate = 0l;

	private int daysBetween;

	// NODE_PARSER_format: how the date will be formatted
	private String formatString = null;

	private Field fieldObject = null;
	private LastValueCache fieldObjectGenCache;
	private LastValueCache localGenCache;
	private Generator fieldObjectGen;
	private int fieldObjectID;

	public FoundingDateGenerator() throws ConfigurationException {
		super(
				"Generates a random founding date beween startdate and enddate - one year");
	}

	public void initialize(int workers) throws ConfigurationException,
			XmlException {

		fieldObject = this.getParentField().getParent().getField("PTS");
		fieldObjectID = fieldObject.getFieldID();
		fieldObjectGen = fieldObject.getGenerator();

		fieldObjectGen.enableLastValueCache();

		fieldObjectGenCache = fieldObject.getGenerator().getLastValueCache();
		localGenCache = getLastValueCache();
		df.setTimeZone(Constants.DEFAULT_TIMEZONE);
	}

	@Override
	public void nextValue(AbstractPDGFRandom rng, GenerationContext gc,
			FieldValueDTO currentFieldValue) throws Exception {

		fieldObjectGen.getNextValue(gc.getID(), gc.getUpdate()
				.getFieldUpdateID(fieldObjectID), gc, currentFieldValue);
		localGenCache.setReferenceIDs(fieldObjectGenCache);

		Object generatedValue = currentFieldValue.getPlainValue();

		if (generatedValue instanceof Number) {
			endDate = ((Number) generatedValue).longValue()
					- Constants.ONE_DAY_IN_ms * 365;
		}

		calcDaysBetween();
		int rand = getRandomSample(0, daysBetween, rng);
		long currentDate = startDate + (rand * Constants.ONE_DAY_IN_ms);

		// set plain for references
		currentFieldValue.setBothValues(dfValue.setValue(currentDate));
	}

	public int getDaysBetweenStartEnd() {
		return daysBetween;
	}

	public long getStartDate() {
		return startDate;
	}

	public long getEndDate() {
		return endDate;
	}

	public String getFormatString() {
		return formatString;
	}

	public void setEndDate(String nodeText) throws XmlException {
		try {
			endDate = parseDate(nodeText);
			calcDaysBetween();
		} catch (XmlException e) {
			error("<" + this.getName() + "> " + e.getMessage());
		}
	}

	public void setStartDate(String nodeText) throws XmlException {
		try {
			startDate = parseDate(nodeText);
			calcDaysBetween();
		} catch (XmlException e) {
			error("<" + this.getName() + "> " + e.getMessage());
		}
	}

	private void setFormatString(String formatString) {
		this.formatString = formatString;
		df = new SimpleDateFormat(formatString, Constants.DEFAULT_LOCALE);
		df.setTimeZone(Constants.DEFAULT_TIMEZONE);
		dfValue = DateFormaterWriteable.getDateFormater(df);
	}

	private long parseDate(String nodeText) throws XmlException {
		try {
			Double tmp = getProject().getXMLPropertyObject(nodeText);
			if (tmp!=null) {
				return tmp.longValue();
			} else {
				return df.parse(nodeText).getTime();
			}

		} catch (ParseException e) {
			error(" does not contain an acceptable date. Value: " + nodeText);
		}
		return 0;
	}

	private void calcDaysBetween() throws XmlException {
		if (startDate != 0 && endDate != 0) {
			long days = (endDate - startDate) / Constants.ONE_DAY_IN_ms;
			if (days <= Integer.MAX_VALUE) {
				daysBetween = (int) days;
			} else {
				error("To much time between <" + NODE_PARSER_start + "> and <"
						+ NODE_PARSER_end + ">. Max " + Integer.MAX_VALUE
						+ " days allowed");
			}
		}
	}

	protected void initStage0_configParsers() throws ConfigurationException {

		setDistributionRequired(false);
		addNodeParser(new StartNodeParser(true, true, this));
		addNodeParser(new FormatNodeParser(true, true, this));
	}

	private class StartNodeParser extends AbstractParser<Generator> {

		public StartNodeParser(boolean required, boolean used, Generator parent)
				throws ConfigurationException {
			super(required, used, NODE_PARSER_start, parent,
					"The static value to be used for all rows.");
		}

		@Override
		protected void parse(Node node) throws XmlException {
			String nodeText = null;
			if (node == null || (nodeText = node.getTextContent()) == null
					|| nodeText.isEmpty()) {
				if (this.isRequired()) {
					error(node, " must not be empty.");
				}
			} else {
				setStartDate(nodeText);
			}
		}
	}

	private class FormatNodeParser extends AbstractParser<Generator> {

		public FormatNodeParser(boolean required, boolean used, Generator parent)
				throws ConfigurationException {
			super(required, used, NODE_PARSER_format, parent,
					"Date or time format");
		}

		@Override
		protected void parse(Node node) throws XmlException {
			String nodeText = null;
			if (node == null || (nodeText = node.getTextContent()) == null
					|| nodeText.isEmpty()) {
				if (this.isRequired()) {
					error(node, "must not be empty.");
				}
			} else {
				setFormatString(nodeText);
			}
		}
	}
}
