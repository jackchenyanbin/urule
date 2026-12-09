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
package com.bstek.urule.builder.resource;

import org.dom4j.Element;

import com.bstek.urule.model.table.CrossDecisionTable;
import com.bstek.urule.parse.deserializer.CrossDecisionTableDeserializer;

/**
 * 交叉决策表资源构建器。KnowledgeBuilder 通过遍历容器中所有 ResourceBuilder 并调用
 * support(root) 来分派资源，因此把根元素为 cross-decision-table 的文件识别为该类型。
 *
 * @author Jacky.gao
 * @since 2026年12月9日
 */
public class CrossDecisionTableResourceBuilder implements ResourceBuilder<CrossDecisionTable> {
	private CrossDecisionTableDeserializer crossDecisionTableDeserializer;

	public CrossDecisionTable build(Element root) {
		return crossDecisionTableDeserializer.deserialize(root);
	}

	public ResourceType getType() {
		return ResourceType.CrossDecisionTable;
	}

	public boolean support(Element root) {
		return crossDecisionTableDeserializer.support(root);
	}

	public void setCrossDecisionTableDeserializer(CrossDecisionTableDeserializer crossDecisionTableDeserializer) {
		this.crossDecisionTableDeserializer = crossDecisionTableDeserializer;
	}
}
