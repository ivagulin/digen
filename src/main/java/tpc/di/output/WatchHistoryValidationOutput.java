/*******************************************************************************
 * Copyright (c) 2013, bankmark and/or its affiliates. All rights reserved. 
 * bankmark UG PROPRIETARY/CONFIDENTIAL. Use is subject to license terms.
 *
 *
 ******************************************************************************/
package tpc.di.output;

import java.io.IOException;
import java.util.HashMap;

import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.UpdateBlackBox.ACTION;
import pdgf.core.dataGenerator.beans.RowDataDTO;
import pdgf.core.dataGenerator.beans.Update;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.output.FileOutputSkeleton;
import pdgf.util.caching.AppendableCache;

/**
 * @author Michael Frank (michael.frank@bankmark.de) 
 * @version 1.0 21.10.2013
 */
public class WatchHistoryValidationOutput extends FileOutputSkeleton {

	public WatchHistoryValidationOutput() throws ConfigurationException {
		super("debug only");
	}

	@Override
	protected void initialize_(int workerCount) throws ConfigurationException,
			XmlException, IOException {
		if (workerCount != 1) {
			throw new ConfigurationException(
					"This output requires a workercount  of 1");
		}

	}

	HashMap<String, ACTION> validate = new HashMap<String, ACTION>();

	@Override
	protected void assembleLine(RowDataDTO r, AppendableCache buffer,
			int threadID) throws IOException {
		Update u = r.getUpdate();
		long id = u.getId();
		ACTION action = u.getAction();
		String c_id = r.fieldValues[2].toString();
		String symbol = r.fieldValues[3].toString();
		String key = c_id + "_" + symbol;
		ACTION previous = validate.put(key, action);
		if (previous != null) {
			switch (previous) {
			case ACTION_NEW:
				if (action != ACTION.ACTION_DELETE) {
					System.out.println(key + " '" + action
							+ "' after NEW. expected 'delete': " + u);
				}
				break;
			case ACTION_CHANGE:
				System.out
						.println(key
								+ " ERROR: previous action was 'change'. we have no changes in watchhistory "
								+ u);
				break;

			case ACTION_DELETE:
				System.out.println(key + " UPDATE after delete! cur action: "
						+ u);
				break;

			default:
				break;
			}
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
