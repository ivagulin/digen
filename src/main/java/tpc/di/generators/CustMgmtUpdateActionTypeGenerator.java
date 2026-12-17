/*******************************************************************************
 * Copyright (c) 2013, bankmark and/or its affiliates. All rights reserved. 
 * bankmark UG PROPRIETARY/CONFIDENTIAL. Use is subject to license terms.
 *
 *
 ******************************************************************************/
package tpc.di.generators;

import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.UpdateBlackBox;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.exceptions.GenerationException;
import pdgf.core.parser.StringParser;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;
import tpc.di.CustomerAccountBlackBox.CustomerAccountUpdate;

/**
 * 
 * @author Michael Frank
 * @version 1.1 Jun 24 2011
 * 
 */
public class CustMgmtUpdateActionTypeGenerator extends Generator {
	private static final String NODE_PARSER_newCustomer = "newCustomer";
	private static final String NODE_PARSER_deleteCustomer = "deleteCustomer";
	private static final String NODE_PARSER_changeCustomer = "changeCustomer";
	private static final String NODE_PARSER_newAccount = "newAccount";
	private static final String NODE_PARSER_deletAccount = "deletAccount";
	private static final String NODE_PARSER_changeAccount = "changeAccount";

	// Default values
	private String newCust = "NEW";
	private String deleteCustomer = "INACT";
	private String changeCust = "UPDCUST";
	private String newAcc = "ADDACCT";
	private String deleteAccount = "CLOSEACCT";
	private String changeAcc = "UPDACCT";

	private static final String NOT_AFFECTED = "NOT_AFFECTED";
	private static final String HISTORICAL = "HISTORICAL";
	private static final String FUTURE = "IN FUTURE";

	public CustMgmtUpdateActionTypeGenerator() throws ConfigurationException {
		super("Simple Action type generator.");
	}

	public void initialize(int workers) throws ConfigurationException,
			XmlException {
//		StringParser sp = (StringParser) getNodeParser(NODE_PARSER_newCustomer);
//		if (sp.isExecuted() && sp.getText() != null && !sp.getText().isEmpty()) {
//			newCust = sp.getText();
//		}
//
//		sp = (StringParser) getNodeParser(NODE_PARSER_deleteCustomer);
//		if (sp.isExecuted() && sp.getText() != null && !sp.getText().isEmpty()) {
//			deleteCustomer = sp.getText();
//		}
//
//		sp = (StringParser) getNodeParser(NODE_PARSER_changeCustomer);
//		if (sp.isExecuted() && sp.getText() != null && !sp.getText().isEmpty()) {
//			changeCust = sp.getText();
//		}
//		sp = (StringParser) getNodeParser(NODE_PARSER_newAccount);
//		if (sp.isExecuted() && sp.getText() != null && !sp.getText().isEmpty()) {
//			newAcc = sp.getText();
//		}
//
//		sp = (StringParser) getNodeParser(NODE_PARSER_deletAccount);
//		if (sp.isExecuted() && sp.getText() != null && !sp.getText().isEmpty()) {
//			deleteAccount = sp.getText();
//		}
//
//		sp = (StringParser) getNodeParser(NODE_PARSER_changeAccount);
//		if (sp.isExecuted() && sp.getText() != null && !sp.getText().isEmpty()) {
//			changeAcc = sp.getText();
//		}

	}

	public void nextValue(AbstractPDGFRandom rng,
			GenerationContext generationContext, FieldValueDTO currentFieldValue) {

		if (generationContext.getUpdate() instanceof CustomerAccountUpdate) {

			getActionSpecial(currentFieldValue, generationContext);
		} else {

			// must be update table

			getAction(currentFieldValue, generationContext);
		}
	}

	protected void getAction(FieldValueDTO currentFieldValue,
			GenerationContext generationContext) {
		final UpdateBlackBox.ACTION action = generationContext.getUpdate()
				.getAction();
		switch (action) {

		case ACTION_CHANGE:
			currentFieldValue.setBothValues(changeCust, action);
			break;
		case ACTION_DELETE:
			currentFieldValue.setBothValues(deleteCustomer, action);
			break;

		case ACTION_NEW:
			currentFieldValue.setBothValues(newCust, action);
			break;
		case NOT_AFFECTED:
			currentFieldValue.setBothValues(NOT_AFFECTED, action);
			break;
		default:
			throw new GenerationException(
					"Developer exception! Unhandled update ACTION enum switch case: '"+action.name()+"'. check UpdateBlackBox.ACTION enum for new values.");
		}
	}

	protected void getActionSpecial(FieldValueDTO currentFieldValue,
			GenerationContext generationContext) {
		final tpc.di.CustomerAccountBlackBox.CaACTION actionType = ((CustomerAccountUpdate) generationContext
				.getUpdate()).getCustomerAccountAction();
		switch (actionType) {
		case NEW:
			currentFieldValue.setBothValues(newCust, actionType);
			break;
		case UPDCUST:
			currentFieldValue.setBothValues(changeCust, actionType);
			break;

		case INACT:
			currentFieldValue.setBothValues(deleteCustomer, actionType);
			break;
		case ADDACCT:
			currentFieldValue.setBothValues(newAcc, actionType);
			break;
		case UPDACCT:
			currentFieldValue.setBothValues(changeAcc, actionType);
			break;
		case CLOSEACCT:
			currentFieldValue.setBothValues(deleteAccount, actionType);
			break;
		case HISTORICAL:
			currentFieldValue.setBothValues(HISTORICAL, actionType);
			break;
		case NOT_AFFECTED:
			currentFieldValue.setBothValues(NOT_AFFECTED, actionType);
			break;
		case IN_FUTURE:
			currentFieldValue.setBothValues(FUTURE, actionType);
			break;
		default:
			throw new GenerationException(
					"DEVELOPER EXCEPTION:  Unhandled CustomerAccountBlackBox.ACTION enum switch case. check enum for new values.");
		}
	}

	protected void initStage0_configParsers() throws ConfigurationException {
		addNodeParser(new StringParser(false, true, NODE_PARSER_newCustomer,
				NODE_PARSER_newCustomer, this){

			@Override
			public void retrieveParsedValues(String value)
					throws XmlException, ConfigurationException {
				newCust=value;
				
			}});
		addNodeParser(new StringParser(false, true, NODE_PARSER_deleteCustomer,
				NODE_PARSER_deleteCustomer, this){

			@Override
			public void retrieveParsedValues(String value)
					throws XmlException, ConfigurationException {
				deleteCustomer=value;
				
			}});
		addNodeParser(new StringParser(false, true, NODE_PARSER_changeCustomer,
				NODE_PARSER_changeCustomer, this){

			@Override
			public void retrieveParsedValues(String value)
					throws XmlException, ConfigurationException {
				changeCust=value;
				
			}});
		addNodeParser(new StringParser(false, true, NODE_PARSER_newAccount,
				NODE_PARSER_newAccount, this){

			@Override
			public void retrieveParsedValues(String value)
					throws XmlException, ConfigurationException {
				newAcc=value;
				
			}});
		addNodeParser(new StringParser(false, true, NODE_PARSER_deletAccount,
				NODE_PARSER_deletAccount, this){

			@Override
			public void retrieveParsedValues(String value)
					throws XmlException, ConfigurationException {
				deleteAccount=value;
				
			}});
		addNodeParser(new StringParser(false, true, NODE_PARSER_changeAccount,
				NODE_PARSER_changeAccount, this){

			@Override
			public void retrieveParsedValues(String value)
					throws XmlException, ConfigurationException {
				changeAcc=value;
				
			}});
	}
}
