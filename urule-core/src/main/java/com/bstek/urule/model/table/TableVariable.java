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
package com.bstek.urule.model.table;

import com.bstek.urule.model.library.Datatype;

/**
 * 交叉决策表中一个维度所使用的变量。交叉表的行、列都是条件维度，再加上交叉单元格的赋值目标，
 * 一共需要三个变量描述，它们只用到“分类 + 名字 + 标签 + 数据类型”，
 * 与 {@link Column}（含宽度、列类型等表格布局信息）语义不同，因此单独建模。
 * datatype 与 variableLabel 不写在文件里，由解析阶段从变量库反查补全。
 *
 * @author Jacky.gao
 * @since 2026年12月9日
 */
public class TableVariable {
	private String variableCategory;
	private String variableName;
	private String variableLabel;
	private Datatype datatype;

	public String getVariableCategory() {
		return variableCategory;
	}
	public void setVariableCategory(String variableCategory) {
		this.variableCategory = variableCategory;
	}
	public String getVariableName() {
		return variableName;
	}
	public void setVariableName(String variableName) {
		this.variableName = variableName;
	}
	public String getVariableLabel() {
		return variableLabel;
	}
	public void setVariableLabel(String variableLabel) {
		this.variableLabel = variableLabel;
	}
	public Datatype getDatatype() {
		return datatype;
	}
	public void setDatatype(Datatype datatype) {
		this.datatype = datatype;
	}
}
