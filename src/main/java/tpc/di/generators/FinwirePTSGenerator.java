/*******************************************************************************
 * Copyright (c) 2013, bankmark and/or its affiliates. All rights reserved. 
 * bankmark UG PROPRIETARY/CONFIDENTIAL. Use is subject to license terms.
 *
 *
 ******************************************************************************/
package tpc.di.generators;

import java.text.MessageFormat;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.HashMap;

import org.apache.log4j.Logger;
import org.w3c.dom.Node;

import pdgf.Controller;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.UpdateBlackBox;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.dbSchema.Field;
import pdgf.core.dbSchema.Table;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.exceptions.GenerationException;
import pdgf.core.parser.AbstractParser;
import pdgf.core.parser.LongParser;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;
import pdgf.util.Constants;
import pdgf.util.caching.MemoryAllocatorIF;
import pdgf.util.caching.SpreadGeneratorCache;
import pdgf.util.caching.SpreadGeneratorCache.CacheOverflowException;
import pdgf.util.io.generator.DateFormaterWriteable;
import tpc.di.MergeUpdateBlackBox;
import tpc.di.TPC_DI_CONSTANTS;

/**
 * Generates date between startdate and enddate
 * 
 * @author Manuel Danisch
 * @version 1.0 08.06.2010
 * 
 */
public class FinwirePTSGenerator extends Generator implements MemoryAllocatorIF {

	private static final Logger log = Logger
			.getLogger(FinwirePTSGenerator.class);
	private static final boolean DEBUG = false;

	public final String NODE_PARSER_start = "startDate";
	public final String NODE_PARSER_end = "endDate";
	public final String NODE_PARSER_format = "format";
	private static final String NODE_PARSER_updateIDOffset = "updateIDOffset";
	private static final String NODE_PARSER_updateIDOffset_desc = " Offset for UpdateID this this Generator is going to use  relatively to the current UpdateID in GenerationContext.getUpdateID() (or   Default offset is 0.";

	private SimpleDateFormat df = new SimpleDateFormat(
			Constants.DATETIME_FORMAT_DEFAULT, Constants.DEFAULT_LOCALE);
	private DateFormaterWriteable dfValue = DateFormaterWriteable
			.getDateFormater(df);
	private static final SpreadGeneratorCache spreadCache = SpreadGeneratorCache
			.instance();

	private long[] spread = new long[] { Long.MIN_VALUE };

	private int currentUpdateID = -1, beginYear = 0, endYear = 0;

	private long currentOffset = 0l, startDate = 0l, endDate = 0l;

	private String formatString = null;

	private Calendar tempCal = Calendar.getInstance(Constants.DEFAULT_TIMEZONE,
			Constants.DEFAULT_LOCALE);

	private int updateIDOffset = 0;

	private Field referenceField = null;
	private int lastValidUpdateID;

	private long lastGeneratedTimestamp = Long.MIN_VALUE;
	private MergeUpdateBlackBox finwireUBB;

	public FinwirePTSGenerator() throws ConfigurationException {
		super("Generates PTS timestamps per quarter for FINWIRE");

	}

	@Override
	public void initialize(int workers) throws ConfigurationException,
			XmlException {
		Controller.getInstance().getDataGenerator()
				.registerMemoryAllocator(this);

		if (getReferenceCount() > 0) {
			referenceField = getReference(0).getRefField();
		} else {
			referenceField = parentField;
		}

		lastValidUpdateID = this.getParentField().getParent()
				.getUpdateBlackBox().getLastUpdateID();
		df.setTimeZone(Constants.DEFAULT_TIMEZONE);
		Table FINWIRE = getProject().getTable(TPC_DI_CONSTANTS.TABLE_FINWIRE);
		finwireUBB = (MergeUpdateBlackBox) FINWIRE.getUpdateBlackBox();

		// do this check only once, not for all clones
		if (!getProject().isClone()) {
			UpdateBlackBox ubb = getParentTable().getUpdateBlackBox();
			for (int i = 0; i <= ubb.getLastUpdateID(); i++) {
				if (ubb.getRowsInUpdate(i) > Integer.MAX_VALUE) {
					throw new ConfigurationException(
							"Scale Factor limit reached. In updateID  "
									+ i
									+ "/"
									+ ubb.getLastUpdateID()
									+ " Table would contain more than Integer.maxValue rows: "
									+ ubb.getRowsInUpdate(i)
									+ ". This would cause an IndexOutOfBoundsException in the used spread[].");
				}
			}
		}
	}

	@Override
	public void nextValue(AbstractPDGFRandom rng, GenerationContext gc,
			FieldValueDTO currentFieldValue) throws Exception {

		// here we cache the "real" updateID. Keep in mind, that updateIDs of
		// sec and fin entries have an offset of -1 compared to cmp updateIDs
		int updateID = gc.getUpdateID();
		if (updateID != currentUpdateID) {
			currentUpdateID = updateID;

			if (Constants.VALIDATE_MODE) {
				updateValuesForNewQuarterAndVerify(gc);
			} else {
				updateValuesForNewQuarter(gc);
			}
		}

		long currentDate = currentOffset
				+ spread[checkedIntCast(gc.getCurRow())];

		if (Constants.VALIDATE_MODE)
			validateTimestampContinuity(gc, currentDate);

		currentFieldValue.setBothValues(dfValue.setValue(currentDate));
	}

	private int checkedIntCast(long row) {
		if (row > Integer.MAX_VALUE || row < 0) {
			throwFailedCheckedCastException(row);
		}
		return (int) row;
	}

	private void throwFailedCheckedCastException(long row) {
		throw new RuntimeException(
				"GenerationContext row: "
						+ row
						+ " is > Integer.MaxValue. Cannot proceed as row is used as array index. "
						+ (row < 0 ? "As row is < 0, it appears that this generator was called via a reference. References DO NOT SUPPORT rowIDs!. A generator accessing gc.getRowID() cannot be referenced!"
								: ""));
	}

	public void updateValuesForNewQuarterAndVerify(
			GenerationContext generationContext) throws XmlException, CacheOverflowException {
		long oldOffset = currentOffset;
		long spreadLength_last = spread.length;
		long spreadMINValue_last = spread[0];
		long spreadMAXValue_last = spread[spread.length - 1];
		long minOff_last = spread[0] + oldOffset;
		long maxOff_last = spread[spread.length - 1] + oldOffset;
		String minOffString_last = dfValue.format(spread[0] + oldOffset);
		String maxOffString_last = dfValue.format(spread[spread.length - 1]
				+ oldOffset);

		updateValuesForNewQuarter(generationContext); // (re-)initialize
		validateSpread();

		long spreadLength = spread.length;
		long spreadMINValue = spread[0];
		long spreadMAXValue = spread[spread.length - 1];
		long minOff = spread[0] + currentOffset;
		long maxOff = spread[spread.length - 1] + currentOffset;
		String minOffString = dfValue.format(spread[0] + currentOffset);
		String maxOffString = dfValue.format(spread[spread.length - 1]
				+ currentOffset);

		boolean hasError = maxOff_last > minOff;
		long offsetDifference = currentOffset - oldOffset;
		long minDifference = minOff - minOff_last;
		long maxDifference = maxOff - maxOff_last;
		if (hasError) {
			log.warn(MessageFormat
					.format("{0}: update time Frame:\n"
							+ "\tOLD spread[{1}] min:{2} \tmax:{3} \toffset:{4} \n"
							+ "\tNEW spread[{5}] min:{6} \tmax:{7} \toffset:{8} \n"
							+ "\tOLD/NEW diff:   [{18}, \t{19}] \tOffsetDiff: {9} \tERROR?: {20}\n"
							+ "\tOLD finalRange: [{10}, \t{11}] \t[{12}, \t{13}] \n"
							+ "\tNEW finalRange: [{14}, \t{15}] \t[{16}, \t{17}]\n",

					(this.getClass().getSimpleName() + this.getNodeInfo()),
							spreadLength_last, spreadMINValue_last,
							spreadMAXValue_last, oldOffset, spreadLength,
							spreadMINValue, spreadMAXValue, currentOffset,
							offsetDifference, minOff_last, maxOff_last,
							minOffString_last, maxOffString_last, minOff,
							maxOff, minOffString, maxOffString, minDifference,
							maxDifference, hasError));
		}
	}

	private void validateTimestampContinuity(GenerationContext gc,
			long timeStamp) {
		if (lastGeneratedTimestamp >= timeStamp) {
			log.warn("VALIDATE MODE ERROR: last timestamp is bigger then current one! last: "
					+ lastGeneratedTimestamp
					+ " this:"
					+ timeStamp
					+ " debug:"
					+ gc);
		}
		lastGeneratedTimestamp = timeStamp;
	}

	private void validateSpread() {

		for (int i = 0; i < spread.length - 1; i++) {
			if (spread[i] >= spread[i + 1]) {
				log.warn("VALIDATE MODE ERROR: SPREAD CACHE ERROR! spread[" + i
						+ "]=" + spread[i] + "  spread[" + (i + 1) + "]="
						+ spread[i + 1]);
			}
		}
	}

	private void updateValuesForNewQuarter(GenerationContext gc)
			throws XmlException, CacheOverflowException {
		// release old resource prior to fetching new one
		// as cache operates on weak references, this may gives us the advantage
		// to release no longer used allocated memory
		spread = null;

		int realUpdateID = gc.getUpdateID();
		int updateID = realUpdateID + updateIDOffset;
		if (updateID > lastValidUpdateID) {
			error("Invalid updateID: '" + updateID
					+ "'. Max value allowed for updateID: ' "
					+ lastValidUpdateID + "'. GenerationContext.updateID="
					+ realUpdateID + " configured updateID offset: "
					+ updateIDOffset);
		}

		int currentYear = beginYear + (updateID / 4);
		int currentQuarter = updateID % 4;

		long currentStartDate = 0l, currentEndDate = 0l;
		int beginMonth = 0, endMonth = 0, endDay = 0;

		switch (currentQuarter) {
		case 0:
			beginMonth = Calendar.JANUARY;
			endMonth = Calendar.MARCH;
			endDay = 31;
			break;
		case 1:
			beginMonth = Calendar.APRIL;
			endMonth = Calendar.JUNE;
			endDay = 30;
			break;
		case 2:
			beginMonth = Calendar.JULY;
			endMonth = Calendar.SEPTEMBER;
			endDay = 30;
			break;
		case 3:
			beginMonth = Calendar.OCTOBER;
			endMonth = Calendar.DECEMBER;
			endDay = 31;
			break;
		}

		// tempCal.clear();
		tempCal.set(currentYear, beginMonth, 1, 0, 0, 0);
		currentStartDate = tempCal.getTimeInMillis();
		// tempCal.clear();
		tempCal.set(currentYear, endMonth, endDay, 23, 59, 59);
		currentEndDate = tempCal.getTimeInMillis();
		// tempCal.clear();

		// we do not generate timestamps until the end of the last quarter
		if (currentEndDate > endDate)
			currentEndDate = endDate;

		long rowsThisUpdate = finwireUBB.getRowsInUpdate(updateID);
		// long rowsThisUpdate2 = gc.getUpdate().getRowsThisUpdate();

		if (rowsThisUpdate > Integer.MAX_VALUE) {
			throw new GenerationException(
					"to much rows in this update! Only Integer.max = "
							+ Integer.MAX_VALUE
							+ " rows allowed for spread generator.");
		}

		long range = currentEndDate - currentStartDate;

		long[] newSpread = spreadCache.getSpread(updateID, referenceField,
				(int) rowsThisUpdate, range);

		// Tripple newTripple = new Tripple(updateID, rowsThisUpdate, range);
		// Tripple t = cache.put(updateID, newTripple);
		// if (t != null) {
		// if (!t.equals(newTripple)) {
		// System.out
		// .println("VALIDATION ERRROR!!!!!: \n\t"
		// + this.getNodeInfo()
		// + "\n\tThis SpreadCache tripple != last spreadCacheTripple \n\tThis:"
		// + newTripple + "\n\tLast:" + t);
		// }
		// } else {
		// System.out.println(this.getNodeInfo()
		// + "updateValuesForNewQuarter \n\t updateID: " + updateID
		// + " rows: " + rowsThisUpdate + " range: " + range
		// + " referenceField:" + referenceField.getNodeInfo()
		// + "\n\tcacheUpdateID:" + currentUpdateID + " newupdateID; "
		// + updateID + "\n\t" + newTripple);
		//
		// }

		if (Constants.VALIDATE_MODE) {
			if (newSpread[newSpread.length - 1] > range) {
				log.warn("VALIDATION ERROR: last value in spread["
						+ (newSpread.length - 1) + "]="
						+ newSpread[newSpread.length - 1]
						+ " exceeds specified range: " + range);
			}

		}

		currentOffset = currentStartDate;

		this.spread = newSpread;
	}

	HashMap<Integer, Tripple> cache = new HashMap<Integer, Tripple>();

	private static class Tripple {
		int updateID;
		long rowsThisUpdate;
		long range;

		public Tripple(int updateID, long rowsThisUpdate, long range) {
			super();
			this.updateID = updateID;
			this.rowsThisUpdate = rowsThisUpdate;
			this.range = range;
		}

		@Override
		public String toString() {
			return "Tripple{updateID: " + updateID + " rows: " + rowsThisUpdate
					+ " range: " + range + "}";
		}

		@Override
		public boolean equals(Object obj) {
			if (obj instanceof Tripple) {
				Tripple that = (Tripple) obj;
				return updateID == that.updateID
						&& rowsThisUpdate == that.rowsThisUpdate
						&& range == that.range;
			}
			return false;
		}

		@Override
		public int hashCode() {
			int hash = 7;
			hash = hash * 31 + updateID;
			hash = hash * 31 + (int) (rowsThisUpdate ^ (rowsThisUpdate >>> 32));
			hash = hash * 31 + (int) (range ^ (range >>> 32));
			return hash;
		}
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
		endDate = parseDate(nodeText);
		if (endDate < 0) {
			throw new XmlException(
					" Specified end date is not an acceptable date.");
		}
		// tempCal.clear();
		tempCal.setTimeInMillis(endDate);
		endYear = tempCal.get(Calendar.YEAR);
	}

	public void setStartDate(String nodeText) throws XmlException {
		startDate = parseDate(nodeText);
		if (endDate < 0) {
			throw new XmlException(
					" Specified start date is not an acceptable date.");
		}
		// tempCal.clear();
		tempCal.setTimeInMillis(startDate);
		beginYear = tempCal.get(Calendar.YEAR);
	}

	private void setFormatString(String formatString) {
		this.formatString = formatString;
		df = new SimpleDateFormat(formatString, Constants.DEFAULT_LOCALE);
		df.setTimeZone(Constants.DEFAULT_TIMEZONE);
		dfValue = DateFormaterWriteable.getDateFormater(df);
	}

	/**
	 * 
	 * @param nodeText
	 * @return -1 if invalid date
	 * @throws XmlException
	 */
	private long parseDate(String nodeText) throws XmlException {
		try {

			return (long) evaluateStringToDate(nodeText, getNodeInfo(), df);
		} catch (XmlException e) {
			error(" does not contain an acceptable date. Value: " + nodeText
					+ ". " + e.getMessage());
		}
		return -1;
	}

	@Override
	public Table getParentTable() {
		return getParentField().getParent();
	}

	@Override
	public long getMemorySize() {
		long maxRowCount;
		Table parentTable = getParentField().getParent();
		if (parentTable.isIncrementalUpdate()) {
			UpdateBlackBox ubb = parentTable.getUpdateBlackBox();
			maxRowCount = Math.max(ubb.getRowsInUpdate(1),
					ubb.getRowsInUpdate(0));

		} else {
			maxRowCount = parentTable.getSize();
		}

		return spreadCache.getRequiredStorageSize(maxRowCount);
	}

	protected void initStage0_configParsers() throws ConfigurationException {
		setReferencesUsed(0, 1);
		setDistributionRequired(false);
		addNodeParser(new EndNodeParser(false, true, this));
		addNodeParser(new StartNodeParser(false, true, this));
		addNodeParser(new FormatString(true, true, this));
		addNodeParser(new LongParser(Integer.MIN_VALUE, Integer.MAX_VALUE,
				false, true, NODE_PARSER_updateIDOffset,
				NODE_PARSER_updateIDOffset_desc, this) {
			@Override
			public void retrieveParsedValues(long value) throws XmlException,
					ConfigurationException {

				updateIDOffset = (int) value;

			}
		});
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
				try {
					setStartDate(nodeText);
				} catch (XmlException e) {
					error(node, e.getMessage());
				}
			}
		}
	}

	private class EndNodeParser extends AbstractParser<Generator> {

		public EndNodeParser(boolean required, boolean used, Generator parent)
				throws ConfigurationException {
			super(required, used, NODE_PARSER_end, parent, "Last Date");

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

				try {
					setEndDate(nodeText);
				} catch (XmlException e) {
					error(node, e.getMessage());
				}
			}
		}
	}

	private class FormatString extends AbstractParser<Generator> {

		public FormatString(boolean required, boolean used, Generator parent)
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
					error(node, " must not be empty.");
				}
			} else {
				setFormatString(nodeText);
			}
		}
	}
}
