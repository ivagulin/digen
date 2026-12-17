/*******************************************************************************
 * Copyright (c) 2013, bankmark and/or its affiliates. All rights reserved. 
 * bankmark UG PROPRIETARY/CONFIDENTIAL. Use is subject to license terms.
 *
 *
 ******************************************************************************/
package tpc.di.output;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.IOException;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.HashMap;

import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.RowDataDTO;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.output.FileOutputSkeleton;
import pdgf.util.caching.AppendableCache;

/**
 * @author Michael Frank (michael.frank@bankmark.de) 
 * @version 1.0 22.10.2013
 */
public class DailyMarketSymbolValidationOutput extends FileOutputSkeleton {
	private HashMap<String, Long> validate;

	public DailyMarketSymbolValidationOutput() throws ConfigurationException {
		super("debug only");
	}

	SimpleDateFormat df = new SimpleDateFormat("yyyyMMdd-HHmmss");

	@Override
	protected void initialize_(int workerCount) throws ConfigurationException,
			XmlException, IOException {
		if (workerCount != 1) {
			throw new ConfigurationException(
					"This output requires a workercount  of 1");
		}
		// Location of file to read

	}

	private void init() throws IOException {
		File file = new File(getOutputDir() + "FINWIRE_FIN_SECandDTS.txt");

		try {
			if (!file.exists() || file.length() <= 0) {
				error("File " + file + " does not exists or is empty");
			}
			System.out.println("init " + this.getClass().getName()
					+ " from file: " + file.getAbsolutePath());

			HashMap<String, Long> map = new HashMap<String, Long>();

			String scan;
			FileReader fr = new FileReader(file);
			BufferedReader br = new BufferedReader(fr);

			while ((scan = br.readLine()) != null) {
				// System.out.println(scan);

				String[] line = scan.split("\\|");
				// System.out.println(Arrays.toString(line));
				long time = df.parse(line[0]).getTime();
				String symb = line[1];
				if (!map.containsKey(symb)) {
					// System.out.println("add " + symb + " time: " + time + " "
					// + line[0]);
					map.put(symb, time);
				} else {
					// System.out.println("add " + symb + " time: " + time + " "
					// + line[0]);
				}
			}
			br.close();

			validate = map;
		} catch (FileNotFoundException e) {
			throw new IOException(e);
		} catch (ParseException e) {
			throw new IOException(e);
		} catch (XmlException e) {
			throw new IOException(e);
		}
		System.out.println("init " + this.getClass().getName() + " from file: "
				+ file.getAbsolutePath() + " -DONE-");
	}

	@Override
	protected void assembleLine(RowDataDTO r, AppendableCache buffer,
			int threadID) throws IOException {
		if (validate == null) {
			init();
		}
		FieldValueDTO dateField = r.fieldValues[2];
		FieldValueDTO symbField = r.fieldValues[3];
		long tradeDate = ((Number) dateField.getPlainValue()).longValue();
		String symbol = symbField.toString();
		// System.out.println("date: " + tradeDate + " symbol:" + symbol);

		Long symbCreationDate = validate.get(symbol);
		if (symbCreationDate == null) {
			System.out.println("Symbol '" + symbol + "'from daily market '"
					+ symbol + "' does not exist in FINWIRE_sec\n\tDEBUG:\n\t"
					+ r.getUpdate());
		} else if (tradeDate < symbCreationDate.longValue()) {
			System.out.println("DailyMarket date " + dateField.toString()
					+ " < symb '" + symbol + "'creation date: "
					+ df.format(symbCreationDate.longValue())
					+ "\n\tDEBUG:\n\t" + r.getUpdate());
		}
	}

	@Override
	protected void tableChanged_(int newTableID, int newTableUpdateID,
			long firstRowID, boolean fileChanged) {
	}

	@Override
	protected void configParsers_() throws ConfigurationException {
	}

}
