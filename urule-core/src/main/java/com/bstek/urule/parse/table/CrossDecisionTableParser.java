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
package com.bstek.urule.parse.table;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.lang3.StringUtils;
import org.dom4j.Element;

import com.bstek.urule.Configure;
import com.bstek.urule.RuleException;
import com.bstek.urule.builder.RulesRebuilder;
import com.bstek.urule.model.library.ResourceLibrary;
import com.bstek.urule.model.library.variable.Variable;
import com.bstek.urule.model.rule.Library;
import com.bstek.urule.model.rule.LibraryType;
import com.bstek.urule.model.rule.Value;
import com.bstek.urule.model.table.Cell;
import com.bstek.urule.model.table.Column;
import com.bstek.urule.model.table.Condition;
import com.bstek.urule.model.table.CrossDecisionTable;
import com.bstek.urule.model.table.Joint;
import com.bstek.urule.model.table.Row;
import com.bstek.urule.model.table.TableVariable;
import com.bstek.urule.parse.Parser;

/**
 * 交叉决策表文件解析器，根元素为 cross-decision-table，文件扩展名 cdt.xml。
 * 文件格式：
 * 
 * <pre>
 * &lt;cross-decision-table salience="1" enabled="true"&gt;
 *     &lt;import-variable-library path="jcr:/project/person.vl.xml"/&gt;
 *     &lt;row-variable var-category="人物" var="age"/&gt;
 *     &lt;column-variable var-category="人物" var="salary"/&gt;
 *     &lt;assign-variable var-category="人物" var="level"/&gt;
 *     &lt;row num="0" height="40"/&gt;
 *     &lt;col num="0" width="120"/&gt;
 *     &lt;!-- 第 0 列是行条件，第 0 行是列条件，其余是交叉单元格的赋值内容 --&gt;
 *     &lt;cell row="1" col="0"&gt;&lt;joint type="and"&gt;&lt;condition op="LessThen"&gt;&lt;value type="Input" content="18" datatype="Integer"/&gt;&lt;/condition&gt;&lt;/joint&gt;&lt;/cell&gt;
 *     &lt;cell row="0" col="1"&gt;&lt;joint type="and"&gt;&lt;condition op="GreaterThen"&gt;&lt;value type="Input" content="10000" datatype="Integer"/&gt;&lt;/condition&gt;&lt;/joint&gt;&lt;/cell&gt;
 *     &lt;cell row="1" col="1"&gt;&lt;value type="Input" content="青少年高收入" datatype="String"/&gt;&lt;/cell&gt;
 * &lt;/cross-decision-table&gt;
 * </pre>
 * 
 * 单元格的 joint/condition/value 结构与普通决策表完全一致，直接复用 {@link CellParser}，
 * 行、列只做前端渲染所需的编号与尺寸记录，因此这里不要求 height/width 属性存在。
 *
 * @author Jacky.gao
 * @since 2026年12月9日
 */
public class CrossDecisionTableParser implements Parser<CrossDecisionTable> {
	private CellParser cellParser;
	private RulesRebuilder rulesRebuilder;

	public CrossDecisionTable parse(Element element) {
		CrossDecisionTable table = new CrossDecisionTable();
		parseTableAttributes(table, element);
		for (Object obj : element.elements()) {
			if (obj == null || !(obj instanceof Element)) {
				continue;
			}
			Element ele = (Element) obj;
			String name = ele.getName();
			if (cellParser.support(name)) {
				table.addCell(cellParser.parse(ele));
			} else if (name.equals("row")) {
				table.addRow(parseRow(ele));
			} else if (name.equals("col")) {
				table.addColumn(parseColumn(ele));
			} else if (name.equals("row-variable")) {
				table.setRowVariable(parseVariable(ele));
			} else if (name.equals("column-variable")) {
				table.setColumnVariable(parseVariable(ele));
			} else if (name.equals("assign-variable")) {
				table.setAssignVariable(parseVariable(ele));
			} else if (name.equals("import-variable-library")) {
				table.addLibrary(new Library(ele.attributeValue("path"), null, LibraryType.Variable));
			} else if (name.equals("import-constant-library")) {
				table.addLibrary(new Library(ele.attributeValue("path"), null, LibraryType.Constant));
			} else if (name.equals("import-action-library")) {
				table.addLibrary(new Library(ele.attributeValue("path"), null, LibraryType.Action));
			} else if (name.equals("import-parameter-library")) {
				table.addLibrary(new Library(ele.attributeValue("path"), null, LibraryType.Parameter));
			} else if (name.equals("remark")) {
				table.setRemark(ele.getText());
			}
		}
		rebuildTable(table);
		return table;
	}

	private void parseTableAttributes(CrossDecisionTable table, Element element) {
		String salience = element.attributeValue("salience");
		if (StringUtils.isNotEmpty(salience)) {
			table.setSalience(Integer.valueOf(salience));
		}
		// 日期格式取自全局配置，与普通决策表保持一致
		SimpleDateFormat sd = new SimpleDateFormat(Configure.getDateFormat());
		String effectiveDate = element.attributeValue("effective-date");
		if (StringUtils.isNotEmpty(effectiveDate)) {
			try {
				table.setEffectiveDate(sd.parse(effectiveDate));
			} catch (ParseException e) {
				throw new RuleException(e);
			}
		}
		String expiresDate = element.attributeValue("expires-date");
		if (StringUtils.isNotEmpty(expiresDate)) {
			try {
				table.setExpiresDate(sd.parse(expiresDate));
			} catch (ParseException e) {
				throw new RuleException(e);
			}
		}
		String enabled = element.attributeValue("enabled");
		if (StringUtils.isNotEmpty(enabled)) {
			table.setEnabled(Boolean.valueOf(enabled));
		}
		String debug = element.attributeValue("debug");
		if (StringUtils.isNotEmpty(debug)) {
			table.setDebug(Boolean.valueOf(debug));
		}
	}

	private Row parseRow(Element element) {
		Row row = new Row();
		row.setNum(parseNum(element.attributeValue("num")));
		String height = element.attributeValue("height");
		if (StringUtils.isNotEmpty(height)) {
			row.setHeight(Integer.valueOf(height));
		}
		return row;
	}

	private Column parseColumn(Element element) {
		Column col = new Column();
		col.setNum(parseNum(element.attributeValue("num")));
		String width = element.attributeValue("width");
		if (StringUtils.isNotEmpty(width)) {
			col.setWidth(Integer.valueOf(width));
		}
		return col;
	}

	private int parseNum(String num) {
		if (StringUtils.isBlank(num)) {
			throw new RuleException("Attribute [num] is required on row and col elements of cross-decision-table.");
		}
		return Integer.valueOf(num);
	}

	private TableVariable parseVariable(Element element) {
		TableVariable variable = new TableVariable();
		variable.setVariableCategory(element.attributeValue("var-category"));
		variable.setVariableName(element.attributeValue("var"));
		variable.setVariableLabel(element.attributeValue("var-label"));
		return variable;
	}

	/**
	 * 与普通决策表一样，文件里保存的是变量名与常量名，需要借助 import 进来的库补全
	 * 标签与数据类型，否则运行期取不到值。这里复用决策表的处理顺序：
	 * 先重建单元格内容，再解析三个维度的变量。
	 */
	private void rebuildTable(CrossDecisionTable table) {
		ResourceLibrary resLibraries = rulesRebuilder.getResourceLibraryBuilder().buildResourceLibrary(table.getLibraries());
		Map<String, String> namedMap = new HashMap<String, String>();
		if (table.getCellMap() != null) {
			for (Cell cell : table.getCellMap().values()) {
				if (cell.getAction() != null) {
					rulesRebuilder.rebuildAction(cell.getAction(), resLibraries, namedMap, false);
				} else if (cell.getValue() != null) {
					rulesRebuilder.rebuildValue(cell.getValue(), resLibraries, namedMap, false);
				} else if (cell.getJoint() != null) {
					Joint joint = cell.getJoint();
					if (joint.getJunction() == null) {
						continue;
					}
					for (Condition condition : safeConditions(joint)) {
						Value value = condition.getValue();
						if (value != null) {
							rulesRebuilder.rebuildValue(value, resLibraries, namedMap, false);
						}
					}
				}
			}
		}
		rebuildVariable(resLibraries, namedMap, table.getRowVariable());
		rebuildVariable(resLibraries, namedMap, table.getColumnVariable());
		rebuildVariable(resLibraries, namedMap, table.getAssignVariable());
	}

	private List<Condition> safeConditions(Joint joint) {
		List<Condition> conditions = joint.getConditions();
		return conditions == null ? Collections.<Condition> emptyList() : conditions;
	}

	private void rebuildVariable(ResourceLibrary resLibraries, Map<String, String> namedMap, TableVariable variable) {
		if (variable == null || StringUtils.isBlank(variable.getVariableName())) {
			return;
		}
		// 找不到变量时 getVariableByName 自己会抛出带分类与名字的异常，无需重复判断
		Variable var = rulesRebuilder.getVariableByName(resLibraries.getVariableCategories(), variable.getVariableCategory(), variable.getVariableName(), namedMap);
		variable.setVariableLabel(var.getLabel());
		variable.setDatatype(var.getType());
	}

	public boolean support(String name) {
		return name.equals("cross-decision-table");
	}

	public void setCellParser(CellParser cellParser) {
		this.cellParser = cellParser;
	}

	public void setRulesRebuilder(RulesRebuilder rulesRebuilder) {
		this.rulesRebuilder = rulesRebuilder;
	}
}
