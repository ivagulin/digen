/*******************************************************************************
 * Copyright (c) 2013, bankmark and/or its affiliates. All rights reserved. 
 * bankmark UG PROPRIETARY/CONFIDENTIAL. Use is subject to license terms.
 *
 *
 ******************************************************************************/
package tpc.di.generators;

import java.util.Date;

import org.w3c.dom.Node;

import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.dbSchema.Project;
import pdgf.core.dbSchema.Reference;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.AbstractParser;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;
import pdgf.util.Constants;
import pdgf.util.io.generator.DateFormaterWriteable;
import tpc.di.TPC_DI_CONSTANTS;

/**
 * Generates date between startdate and enddate
 * 
 * @author Michael Frank
 * @version 1.0 08.06.2011
 * 
 */
public class BirthdayGenerator extends Generator {
	private static final int DAYS_PER_CENTURY = Constants.DAYS_PER_CENTURY;

	public final String NODE_PARSER_format = "format";

	private boolean isCustomerMgmt = false;
	private long batchDate = 0l;
	private String formatString = Constants.DATETIME_FORMAT_DEFAULT;
	private DateFormaterWriteable df = DateFormaterWriteable
			.getDateFormater(formatString);

	private double errorRate = 0.0;

	private boolean isCustomerOrAccount;

	private int customerOrAccountUpdateIDOffset;

	private Reference batchDateReference;

	private final Date cachedDate = new Date(1);

	public BirthdayGenerator() throws ConfigurationException {
		super("Generates a birthdate");
	}

	@Override
	public void nextValue(AbstractPDGFRandom rng, GenerationContext gc,
			FieldValueDTO currentFieldValue) throws Exception {

		if (isCustomerMgmt) {

			batchDate = getLongFromPlainReference(0, 0, gc);

		} else if (isCustomerOrAccount) {
			int upID = gc.getUpdateID();

			// we are currently generating the historical load: customerMgmt
			if (upID <= customerOrAccountUpdateIDOffset) {
				batchDate = getLongFromPlainReference(0, 0, gc);

				// we are currently generating NOT for historical load. UpID
				// must start at 1
			} else {
				upID = upID - customerOrAccountUpdateIDOffset;
				// if (upID <= 0) {
				// throw new GeneratorException("updateID was <= 0");
				// }
				batchDate = getLongFromPlainReference(upID, upID, gc);

			}
		} else {
			batchDate = getLongFromPlainReference(0, gc.getUpdateID(), gc);

		}

		if (batchDate < 0) {
			error(this.getXmlNode()
					+ " referenced batch date is not an valid date: '"
					+ batchDate + "'");

		}

		double probability = rng.nextDouble();
		double firstCase = 1 - errorRate * 2;

		long currentDate = batchDate;

		int randDays = rng.nextInt(DAYS_PER_CENTURY) + 1;

		if (probability <= firstCase) {
			currentDate = currentDate
					- ((DAYS_PER_CENTURY - randDays) * Constants.ONE_DAY_IN_ms);
		} else if (probability <= firstCase + errorRate) {
			currentDate = currentDate + randDays * Constants.ONE_DAY_IN_ms;
		} else {
			currentDate = currentDate
					- ((2 * DAYS_PER_CENTURY - randDays) * Constants.ONE_DAY_IN_ms);
		}

		// also set same obj as plain for references.this works because
		// DateFvDtoValueFormater extends Number and call .longValue() returns
		// 'currentDate'
		currentFieldValue.setBothValues(df.setValue(currentDate));

	}

	public Long getLongFromPlainReference(long id, int updateID,
			GenerationContext gc) throws Exception {
		Object tmp = batchDateReference.getReferencedValue(id, updateID, gc)
				.getPlainValue();
		if (tmp instanceof Number) {
			return ((Number) tmp).longValue();
		} else {
			error("Reference " + batchDateReference
					+ " did not contain a Number");
		}
		return 0L;
	}

	public String getFormatString() {
		return formatString;
	}

	private void setFormatString(String formatString) {
		this.formatString = formatString;
		df = DateFormaterWriteable.getDateFormater(formatString);
	}

	@Override
	protected void initStage0_configParsers() throws ConfigurationException {
		setReferencesUsed(1, 1);
		addNodeParser(new FormatString(true, true, this));
	}

	@Override
	public void initialize(int workers) throws ConfigurationException,
			XmlException {

		batchDateReference = getReference(0);
		if (!batchDateReference.getRefTableName().equals(
				TPC_DI_CONSTANTS.TABLE_BATCH_DATE)) {
			error(" Generator requires a reference to table '"
					+ TPC_DI_CONSTANTS.TABLE_BATCH_DATE + "'");
		}
		Double d = TPC_DI_CONSTANTS.PROPERTY.CMAcctDOBErrPct.get(this);
		if (d == null || d.isNaN()) {
			throw new ConfigurationException(this.getNodeInfo()
					+ " is missing <" + Project.NODE_PARSER_property + "  '"
					+ TPC_DI_CONSTANTS.PROPERTY.CMAcctDOBErrPct
					+ "' in Schema configuration file");
		}
		errorRate = d;

		String parentTableName = getParentField().getParent().getName();
		isCustomerMgmt = parentTableName
				.equals(TPC_DI_CONSTANTS.TABLE_CustomerMgmtHelper);

		isCustomerOrAccount = parentTableName
				.equals(TPC_DI_CONSTANTS.TABLE_CUSTOMER)
				|| parentTableName.equals(TPC_DI_CONSTANTS.TABLE_ACCOUNT);
		if (isCustomerOrAccount) {
			customerOrAccountUpdateIDOffset = getProject().getTable(
					TPC_DI_CONSTANTS.TABLE_CustomerMgmtHelper)
					.getUpdateLastID();
		}
	}

	private class FormatString extends AbstractParser<BirthdayGenerator> {

		public FormatString(boolean required, boolean used,
				BirthdayGenerator parent) throws ConfigurationException {
			super(required, used, NODE_PARSER_format, parent,
					"Date or time format");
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
				setFormatString(nodeText);
			}
		}
	}
}
