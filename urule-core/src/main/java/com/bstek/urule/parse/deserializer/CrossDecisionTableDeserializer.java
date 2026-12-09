/*******************************************************************************
 * Copyright 2017 Bstek
 * 
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not
 * use this file except in compliance with the License.  You may obtain a copy
 * of the License at
 * 
 *   http://www.apache.org/licenses/LICENSE-2.0
 * 
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.  See the
 * License for the specific language governing permissions and limitations under
 * the License.
 ******************************************************************************/
package com.bstek.urule.parse.deserializer;

import org.dom4j.Element;

import com.bstek.urule.model.table.CrossDecisionTable;
import com.bstek.urule.parse.table.CrossDecisionTableParser;

/**
 * 交叉决策表反序列化器，与普通决策表一样只是解析器的门面。
 *
 * @author Jacky.gao
 * @since 2026年12月9日
 */
public class CrossDecisionTableDeserializer implements Deserializer<CrossDecisionTable> {
	public static final String BEAN_ID = "urule.crossDecisionTableDeserializer";
	private CrossDecisionTableParser crossDecisionTableParser;

	public CrossDecisionTable deserialize(Element root) {
		return crossDecisionTableParser.parse(root);
	}

	public boolean support(Element root) {
		return crossDecisionTableParser.support(root.getName());
	}

	public void setCrossDecisionTableParser(CrossDecisionTableParser crossDecisionTableParser) {
		this.crossDecisionTableParser = crossDecisionTableParser;
	}
}
