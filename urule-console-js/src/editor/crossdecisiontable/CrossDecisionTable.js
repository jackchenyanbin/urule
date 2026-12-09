/**
 * 交叉决策表前端设计器。
 *
 * 与向导式决策表编辑器（editor/decisiontable）共用同一套单元格编辑组件：
 * 条件单元格用 urule.CellCondition（Raphael 画布 + 对话框），赋值单元格用 urule.CellContent
 * （内联 urule.InputType），因此这里不引入 Handsontable，直接用普通 table 渲染矩阵。
 *
 * 矩阵约定（与后端 CrossDecisionTable.ROW_CRITERIA_COLUMN/COL_CRITERIA_ROW 一致）：
 * 第 0 列存放"行维度"的条件，第 0 行存放"列维度"的条件，其余交叉单元格存放赋值内容。
 * 一个单元格对应服务端 Cell 对象，row/col 从 0 开始，不做纵向合并。
 *
 * @author Jacky.gao
 * @since 2026年12月9日
 */
import {getParameter,ajaxSave} from '../../Utils.js';
import {MsgBox} from 'flowdesigner';

window._dirty=false;
window._setDirty=function(){
	if(window._dirty){
		return;
	}
	window._dirty=true;
	$("#saveButton").html("<i class='rf rf-save'></i> *保存");
	$("#saveButton").removeClass("disabled");
	$("#saveButtonNewVersion").html("<i class='rf rf-savenewversion'></i> *保存新版本");
	$("#saveButtonNewVersion").removeClass("disabled");
};

(function(){
	if(!window.URule){
		window.URule={};
	}

	//第 0 列是行维度的条件列，第 0 行是列维度的条件行，所以矩阵至少 2x2 才有意义
	var ROW_CRITERIA_COLUMN=0;
	var COL_CRITERIA_ROW=0;
	var MIN_ROW_COUNT=2;
	var MIN_COL_COUNT=2;

	URule.CrossDecisionTable=function(id){
		//公共组件在库文件刷新时会回调注册对象的 initMenu，与普通决策表做法一致
		window._VariableValueArray.push(this);
		window._ParameterValueArray.push(this);
		var self=this;
		var container=$("#"+id);
		this.container=container;
		this.properties=[];

		var buttons=`<nav class="navbar navbar-default" style="margin: 5px">
			<div>
				<div>
					<div class="btn-group navbar-btn" style="margin-top:0px;margin-bottom: 0px;margin-left: 5px" role="group" aria-label="...">
						<button id="addRowButton" type="button" class="btn btn-default btn-sm"><i class="glyphicon glyphicon-plus"></i> 添加行</button>
						<button id="deleteRowButton" type="button" class="btn btn-default btn-sm"><i class="glyphicon glyphicon-minus"></i> 删除行</button>
						<button id="addColButton" type="button" class="btn btn-default btn-sm"><i class="glyphicon glyphicon-plus"></i> 添加列</button>
						<button id="deleteColButton" type="button" class="btn btn-default btn-sm"><i class="glyphicon glyphicon-minus"></i> 删除列</button>
					</div>
					<div class="btn-group btn-group-sm navbar-btn" style="margin-left:5px;margin-top:0px;margin-bottom: 0px" role="group" aria-label="...">
						<button id="configVarButton" type="button" class="btn btn-default"><i class="rf rf-variable"></i> 变量库</button>
						<button id="configConstantsButton" type="button" class="btn btn-default"><i class="rf rf-constant"></i> 常量库</button>
						<button id="configActionButton" type="button" class="btn btn-default"><i class="rf rf-action"></i> 动作库</button>
						<button id="configParameterButton" type="button" class="btn btn-default"><i class="rf rf-parameter"></i> 参数库</button>
					</div>
					<div class="btn-group btn-group-sm navbar-btn" style="margin-top:0px;margin-bottom: 0px" role="group" aria-label="...">
						<button id="saveButton" type="button" class="btn btn-default disabled"><i class="rf rf-save"></i> 保存</button>
						<button id="saveButtonNewVersion" type="button" class="btn btn-default disabled"><i class="rf rf-savenewversion"></i> 保存新版本</button>
					</div>
		        </div>
			</div>
		</nav>`;
		container.append(buttons);

		var remarkContainer=$("<div style='margin:5px 5px 5px 15px'></div>");
		container.append(remarkContainer);
		this.remark=new Remark(remarkContainer);

		//规则属性（优先级、生效/失效日期等），与普通决策表共用 urule.RuleProperty
		var propContainer=$("<div style='margin:5px 5px 5px 15px;border: solid 1px #dddddd;border-radius:5px'></div>");
		container.append(propContainer);
		this.propertyContainer=$("<span>").css({"padding":"10px"});
		var addProp=$("<button type='button' class='rule-add-property btn btn-link'>添加属性</button>");
		propContainer.append(addProp);
		propContainer.append(this.propertyContainer);
		var onPropClick=function(menuItem){
			self.addProperty(new urule.RuleProperty(self,menuItem.name,menuItem.defaultValue,menuItem.editorType));
		};
		this.propertyMenu=new URule.menu.Menu({
			menuItems:[{
				label:"优先级",
				name:"salience",
				defaultValue:"10",
				editorType:1,
				onClick:onPropClick
			},{
				label:"生效日期",
				name:"effective-date",
				defaultValue:"",
				editorType:2,
				onClick:onPropClick
			},{
				label:"失效日期",
				name:"expires-date",
				defaultValue:"",
				editorType:2,
				onClick:onPropClick
			},{
				label:"是否启用",
				name:"enabled",
				defaultValue:true,
				editorType:3,
				onClick:onPropClick
			},{
				label:"允许调试信息输出",
				name:"debug",
				defaultValue:true,
				editorType:3,
				onClick:onPropClick
			}]
		});
		addProp.click(function(e){
			self.propertyMenu.show(e);
		});

		//三个维度变量的选择区
		this.dimensionBar=$(`<div style='margin:5px 5px 5px 15px;padding:5px;border:solid 1px #dddddd;border-radius:5px;background:#fdfdfd'></div>`);
		container.append(this.dimensionBar);
		this.dimensionLabels={};
		$.each([{key:"rowVariable",label:"行维度"},{key:"columnVariable",label:"列维度"},{key:"assignVariable",label:"赋值变量"}],function(index,item){
			$(`<span style='margin-left:10px'>${item.label}：</span>`).appendTo(self.dimensionBar);
			//generateContainer 生成的"可点击文本"是编辑器各组件的统一交互方式
			var valueLabel=generateContainer();
			valueLabel.css({"color":"darkcyan","margin-right":"15px"});
			URule.setDomContent(valueLabel,"请选择变量");
			valueLabel.appendTo(self.dimensionBar);
			valueLabel.click(function(e){
				//菜单是三个维度共用的，点击时记录当前正在配置哪个维度
				self.dimensionKey=item.key;
				self.dimensionMenu.show(e);
			});
			self.dimensionLabels[item.key]=valueLabel;
		});
		$(`<span style='margin-left:15px;color:#999'>说明：最左列为行维度条件，首行为列维度条件，交叉单元格为命中后要执行的赋值</span>`).appendTo(this.dimensionBar);

		this.tableContainer=$("<div style='margin:5px 15px;overflow:auto'></div>");
		container.append(this.tableContainer);

		$("#addRowButton").click(function(){
			self.addRow();
		});
		$("#deleteRowButton").click(function(){
			self.removeRow();
		});
		$("#addColButton").click(function(){
			self.addCol();
		});
		$("#deleteColButton").click(function(){
			self.removeCol();
		});

		$("#configVarButton").click(function(){
			if(!self.configVarDialog){
				self.configVarDialog=new urule.ConfigVariableDialog(self);
			}
			self.configVarDialog.open();
		});
		$("#configConstantsButton").click(function(){
			if(!self.configConstantDialog){
				self.configConstantDialog=new urule.ConfigConstantDialog(self);
			}
			self.configConstantDialog.open();
		});
		$("#configActionButton").click(function(){
			if(!self.configActionDialog){
				self.configActionDialog=new urule.ConfigActionDialog(self);
			}
			self.configActionDialog.open();
		});
		$("#configParameterButton").click(function(){
			if(!self.configParameterDialog){
				self.configParameterDialog=new urule.ConfigParameterDialog(self);
			}
			self.configParameterDialog.open();
		});

		$("#saveButton").click(function(){
			save(false);
		});
		$("#saveButtonNewVersion").click(function(){
			save(true);
		});

		function save(newVersion){
			if($("#saveButton").hasClass("disabled")){
				return false;
			}
			var file=getParameter('file'),xml;
			try{
				xml=encodeURIComponent(self.toXml());
			}catch(ex){
				MsgBox.alert(typeof ex=="string"?ex:ex.message);
				return false;
			}
			var postData={content:xml,file:file,newVersion:newVersion};
			var url=window._server+'/common/saveFile';
			if(newVersion){
				bootbox.prompt("请输入新版本描述.",function(versionComment){
					if(!versionComment){
						return;
					}
					postData.versionComment=versionComment;
					ajaxSave(url,postData,function(){
						self.resetState();
					});
				});
			}else{
				ajaxSave(url,postData,function(){
					self.resetState();
					MsgBox.alert('保存成功!');
				});
			}
		}

		self.load();
		self.renderTable();
		self.initMenu();
		self.resetState();
	};

	URule.CrossDecisionTable.prototype={

		//------------------------------------------------------------------
		// 数据访问：模型对象来自服务端 /common/loadXml，字段名与 CrossDecisionTable 一致
		//------------------------------------------------------------------

		getTableData:function(){
			return this.crossTable;
		},

		getRowDatas:function(){
			var table=this.crossTable;
			if(!table.rows){
				table.rows=[];
			}
			return table.rows;
		},

		getColDatas:function(){
			var table=this.crossTable;
			if(!table.columns){
				table.columns=[];
			}
			return table.columns;
		},

		/**
		 * 服务端返回的是 cellMap（键为 "row,col"），与普通决策表一样转成数组后就地维护，
		 * 保存时再按位置写回，避免依赖字典顺序。
		 */
		getCellDatas:function(){
			var table=this.crossTable,cellMap=table.cellMap;
			if(!table.cells && cellMap){
				table.cells=[];
				for(var p in cellMap){
					table.cells.push(cellMap[p]);
				}
			}
			if(!table.cells){
				table.cells=[];
			}
			return table.cells;
		},

		getRowData:function(row){
			var rows=this.getRowDatas();
			for(var i=0;i<rows.length;i++){
				if(rows[i].num==row){
					return rows[i];
				}
			}
			return null;
		},

		getColData:function(col){
			var cols=this.getColDatas();
			for(var i=0;i<cols.length;i++){
				if(cols[i].num==col){
					return cols[i];
				}
			}
			return null;
		},

		getCellData:function(row,col){
			var cells=this.getCellDatas();
			for(var i=0;i<cells.length;i++){
				if(cells[i].row==row && cells[i].col==col){
					return cells[i];
				}
			}
			return null;
		},

		ensureCellData:function(row,col){
			var cellData=this.getCellData(row,col);
			if(!cellData){
				cellData={row:row,col:col,rowspan:1};
				this.getCellDatas().push(cellData);
			}
			return cellData;
		},

		countRows:function(){
			return this.getRowDatas().length;
		},

		countCols:function(){
			return this.getColDatas().length;
		},

		//------------------------------------------------------------------
		// 单元格内容
		//------------------------------------------------------------------

		/**
		 * 单元格类型由位置决定，不依赖普通决策表里的列 type。
		 */
		getCellType:function(row,col){
			if(row==COL_CRITERIA_ROW && col==ROW_CRITERIA_COLUMN){
				return "Corner";
			}
			if(col==ROW_CRITERIA_COLUMN){
				return "RowCriteria";
			}
			if(row==COL_CRITERIA_ROW){
				return "ColumnCriteria";
			}
			return "Assignment";
		},

		/**
		 * 惰性创建单元格编辑组件并缓存在 Cell 数据上，这样刷新表格不会丢失已配置的条件画布。
		 * 条件单元格的画布挂在游离 div 上（打开对话框时才搬进对话框），单元格里只显示摘要。
		 */
		getCellContent:function(row,col){
			var cellData=typeof row=="object"?row:this.getCellData(row,col);
			if(!cellData.cellContent){
				var type=this.getCellType(cellData.row,cellData.col);
				if(type=="RowCriteria" || type=="ColumnCriteria"){
					cellData.cellContent=new urule.CellCondition("<div/>");
					if(cellData.joint){
						cellData.cellContent.initData(cellData.joint);
					}
				}else if(type=="Assignment"){
					cellData.cellContent=new urule.CellContent($("<div/>"));
					if(cellData.value){
						cellData.cellContent.initData(cellData.value);
					}
				}
			}
			return cellData.cellContent;
		},

		//------------------------------------------------------------------
		// 渲染
		//------------------------------------------------------------------

		renderTable:function(){
			var self=this,rows=this.getRowDatas(),cols=this.getColDatas();
			var table=$("<table class='table table-bordered' style='width:auto;background:#fff;margin-bottom:0'></table>");
			var tbody=$("<tbody></tbody>");
			table.append(tbody);
			$.each(rows,function(index,rowData){
				//后端以 num 作为坐标（CrossDecisionTable.getCell(row,col)），这里不用数组下标
				var r=rowData.num,tr=$("<tr>");
				$.each(cols,function(cIndex,colData){
					var c=colData.num,cellData=self.ensureCellData(r,c);
					var td=$("<td>").css({
						"min-width":(colData.width||160)+"px",
						"height":(rowData.height||40)+"px",
						"vertical-align":"middle",
						"cursor":"pointer"
					});
					var type=self.getCellType(r,c);
					if(type=="RowCriteria" || type=="ColumnCriteria"){
						td.css("background","#fdfdf6");
						self.renderCriteriaCell(td,cellData,type);
					}else if(type=="Assignment"){
						self.renderAssignCell(td,cellData);
					}else{
						td.css("background","#f5f5f5");
						td.append($("<span style='color:#999'>条件＼结果</span>"));
					}
					tr.append(td);
				});
				tbody.append(tr);
			});
			this.tableContainer.empty().append(table);
		},

		/**
		 * 条件单元格：显示条件摘要 + 配置/清空按钮，点击配置时把 CellCondition 画布搬进对话框。
		 */
		renderCriteriaCell:function(td,cellData,type){
			var self=this;
			var wrapper=$("<div></div>");
			td.append(wrapper);
			var displayContainer=$("<span></span>");
			wrapper.append(displayContainer);
			var configButton=$(`<span class="attribute-operation" style="color:#3c763d;margin-left:5px"><i class="glyphicon glyphicon-cog" style="cursor:pointer" title="配置条件"></i></span>`);
			wrapper.append(configButton);
			var cleanButton=$(`<span class="attribute-operation" style="color:#d9534f;margin-left:3px"><i class="glyphicon glyphicon-trash" style="cursor:pointer" title="清空条件"></i></span>`);
			wrapper.append(cleanButton);

			function refresh(){
				displayContainer.empty();
				displayContainer.append(self.getCellContent(cellData).getDisplayContainer());
			}
			refresh();

			configButton.click(function(){
				var dimension=type=="RowCriteria"?self.crossTable.rowVariable:self.crossTable.columnVariable;
				var dimensionName=type=="RowCriteria"?"行维度":"列维度";
				if(!dimension || !dimension.variableName){
					MsgBox.alert('请先选择'+dimensionName+'变量，再配置条件.');
					return;
				}
				var dialogContent=$("<div/>");
				var content=self.getCellContent(cellData);
				content.renderTo(dialogContent);
				MsgBox.showDialog(dimensionName+"条件："+self.describeVariable(dimension),dialogContent,[],[{
					name:'hide.bs.modal',
					callback:refresh
				}],true);
			});

			cleanButton.click(function(){
				//MsgBox.confirm 的回调只在点击"确认"后执行
				MsgBox.confirm("确定要清空当前条件吗？",function(){
					self.getCellContent(cellData).clean();
					refresh();
				});
			});
		},

		/**
		 * 赋值单元格：把 InputType 直接内联在单元格里编辑。
		 */
		renderAssignCell:function(td,cellData){
			var content=this.getCellContent(cellData);
			if(content){
				td.append(content.container);
			}
		},

		describeVariable:function(variable){
			if(!variable || !variable.variableName){
				return "未选择";
			}
			var category=variable.variableCategory=="parameter"?"参数":variable.variableCategory;
			return (category||"")+"."+variable.variableLabel;
		},

		//------------------------------------------------------------------
		// 结构调整（统一在末尾增删，保证 num 连续，单元格坐标不需要整体平移）
		//------------------------------------------------------------------

		addRow:function(){
			var row=this.countRows();
			this.getRowDatas().push({num:row,height:40});
			for(var c=0;c<this.countCols();c++){
				this.ensureCellData(row,c);
			}
			this.setDirty();
			this.renderTable();
		},

		removeRow:function(){
			var rows=this.getRowDatas();
			if(rows.length<=MIN_ROW_COUNT){
				MsgBox.alert("交叉决策表至少保留两行（首行为列维度条件行）.");
				return;
			}
			var row=rows.length-1;
			this.removeCellDataOfRow(row);
			rows.splice(row,1);
			this.setDirty();
			this.renderTable();
		},

		addCol:function(){
			var col=this.countCols();
			this.getColDatas().push({num:col,width:160});
			for(var r=0;r<this.countRows();r++){
				this.ensureCellData(r,col);
			}
			this.setDirty();
			this.renderTable();
		},

		removeCol:function(){
			var cols=this.getColDatas();
			if(cols.length<=MIN_COL_COUNT){
				MsgBox.alert("交叉决策表至少保留两列（首列为行维度条件列）.");
				return;
			}
			var col=cols.length-1;
			this.removeCellDataOfCol(col);
			cols.splice(col,1);
			this.setDirty();
			this.renderTable();
		},

		removeCellDataOfRow:function(row){
			var cells=this.getCellDatas();
			for(var i=cells.length-1;i>=0;i--){
				if(cells[i].row==row){
					cells.splice(i,1);
				}
			}
		},

		removeCellDataOfCol:function(col){
			var cells=this.getCellDatas();
			for(var i=cells.length-1;i>=0;i--){
				if(cells[i].col==col){
					cells.splice(i,1);
				}
			}
		},

		//------------------------------------------------------------------
		// 维度变量选择
		//------------------------------------------------------------------

		addProperty:function(property){
			this.propertyContainer.append(property.getContainer());
			this.properties.push(property);
			window._setDirty();
		},

		setDirty:function(){
			window._setDirty();
		},

		resetState:function(){
			window._dirty=false;
			$("#saveButton").html("<i class='rf rf-save'></i> 保存");
			$("#saveButton").addClass("disabled");
			$("#saveButtonNewVersion").html("<i class='rf rf-savenewversion'></i> 保存新版本");
			$("#saveButtonNewVersion").addClass("disabled");
		},

		refreshDimensionLabels:function(){
			var self=this,table=this.crossTable;
			if(!table){
				return;
			}
			$.each(["rowVariable","columnVariable","assignVariable"],function(index,key){
				var variable=table[key],text=variable&&variable.variableName?self.describeVariable(variable):"请选择变量";
				URule.setDomContent(self.dimensionLabels[key],text);
			});
		},

		/**
		 * 变量库、参数库加载完成后会被回调（见 common/URule.js 的 refreshXxxLibraries），
		 * 这里重建维度选择菜单。参数库在界面上要伪装成名为"参数"的变量分类，与普通决策表一致。
		 */
		initMenu:function(){
			var self=this,library=[];
			$.each(window._uruleEditorVariableLibraries||[],function(index,lib){
				if(lib.type!="parameter"){
					library.push(lib);
				}
			});
			var parameters=window._uruleEditorParameterLibraries||[];
			if(parameters.length>0){
				$.each(parameters,function(index,p){
					library.push([{
						name:"参数",
						type:"parameter",
						variables:p
					}]);
				});
			}
			var onVariableClick=function(menuItem){
				//menuItem.parent 是子菜单，parent.parent 才是变量分类
				var category=menuItem.parent.parent;
				var variableCategory=category.label=="参数"?"parameter":category.label;
				var dimension=self.dimensionKey;
				self.crossTable[dimension]={
					variableCategory:variableCategory,
					variableName:menuItem.name,
					variableLabel:menuItem.label,
					datatype:menuItem.datatype
				};
				self.refreshDimensionLabels();
				self.setDirty();
			};
			var config={menuItems:[]};
			$.each(library,function(index,categories){
				$.each(categories||[],function(i,category){
					var variables=category.variables;
					if(!variables || variables.length==0){
						return;
					}
					var menuItem={
						label:category.name,
						icon:category.type=="parameter"?"glyphicon glyphicon-th-list":"glyphicon glyphicon-tasks",
						subMenu:{menuItems:[]}
					};
					$.each(variables,function(j,variable){
						menuItem.subMenu.menuItems.push({
							icon:"glyphicon glyphicon-tasks",
							name:variable.name,
							label:variable.label,
							datatype:variable.type,
							onClick:onVariableClick
						});
					});
					config.menuItems.push(menuItem);
				});
			});
			if(this.dimensionMenu){
				this.dimensionMenu.setConfig(config);
			}else{
				this.dimensionMenu=new URule.menu.Menu(config);
			}
		},

		//------------------------------------------------------------------
		// 序列化与加载
		//------------------------------------------------------------------

		dimensionToXml:function(tagName,variable){
			var xml="<"+tagName;
			if(variable && variable.variableName){
				var category=variable.variableCategory=="parameter"?"参数":variable.variableCategory;
				xml+=" var-category=\""+category+"\" var=\""+variable.variableName+"\" var-label=\""+variable.variableLabel+"\" datatype=\""+variable.datatype+"\"";
			}else if(variable && variable.variableCategory){
				xml+=" var-category=\""+(variable.variableCategory=="parameter"?"参数":variable.variableCategory)+"\" var=\"\"";
			}else{
				xml+=" var-category=\"\" var=\"\"";
			}
			return xml+="/>";
		},

		toXml:function(){
			var self=this,table=this.getTableData(),
				cells=this.getCellDatas(),
				rows=this.getRowDatas(),
				cols=this.getColDatas(),
				libraries=[];
			if(!table.rowVariable || !table.rowVariable.variableName){
				throw "请先选择行维度变量！";
			}
			if(!table.columnVariable || !table.columnVariable.variableName){
				throw "请先选择列维度变量！";
			}
			$.each(constantLibraries,function(index,path){
				libraries.push({type:"Constant",path:path});
			});
			$.each(actionLibraries,function(index,path){
				libraries.push({type:"Action",path:path});
			});
			$.each(variableLibraries,function(index,path){
				libraries.push({type:"Variable",path:path});
			});
			$.each(parameterLibraries,function(index,path){
				libraries.push({type:"Parameter",path:path});
			});

			var xml="<cross-decision-table";
			for(var i=0;i<this.properties.length;i++){
				xml+=" "+this.properties[i].toXml();
			}
			xml+=">";
			xml+=this.remark.toXml();
			$.each(libraries,function(index,library){
				var type=library.type,path=library.path;
				if(type=="Variable"){
					xml+="<import-variable-library path=\""+path+"\"/>";
				}else if(type=="Constant"){
					xml+="<import-constant-library path=\""+path+"\"/>";
				}else if(type=="Action"){
					xml+="<import-action-library path=\""+path+"\"/>";
				}else if(type=="Parameter"){
					xml+="<import-parameter-library path=\""+path+"\"/>";
				}
			});
			xml+=this.dimensionToXml("row-variable",table.rowVariable);
			xml+=this.dimensionToXml("column-variable",table.columnVariable);
			xml+=this.dimensionToXml("assign-variable",table.assignVariable);

			var hasAssign=false;
			$.each(cells,function(index,cell){
				var content=self.getCellContent(cell);
				if(!content){
					return;
				}
				var cellXml=content.toXml();
				//空条件(<joint type="and"></joint>)与未填值的单元格都不写入文件，
				//后端遇到缺失单元格会跳过，不会产生无效规则
				if(!cellXml || /^<joint\s+type="\w+"><\/joint>$/.test(cellXml)){
					return;
				}
				if(cellXml.indexOf("<value")===0){
					hasAssign=true;
				}
				xml+="<cell row=\""+cell.row+"\" col=\""+cell.col+"\" rowspan=\""+(cell.rowspan||1)+"\">";
				xml+=cellXml;
				xml+="</cell>";
			});
			if(hasAssign && (!table.assignVariable || !table.assignVariable.variableName)){
				throw "交叉单元格中已有赋值内容，请先选择赋值变量！";
			}

			$.each(rows,function(index,row){
				xml+="<row num=\""+row.num+"\" height=\""+(row.height||40)+"\"/>";
			});
			$.each(cols,function(index,col){
				xml+="<col num=\""+col.num+"\" width=\""+(col.width||160)+"\"/>";
			});
			xml+="</cross-decision-table>";
			return xml;
		},

		load:function(){
			var self=this,file=getParameter("file");
			if(!file){
				//统一用 MsgBox，vendored bootbox 的确定按钮是英文 "OK"
				MsgBox.alert("<span style='color: red'>未指定要编辑的文件.</span>");
				return;
			}
			$.ajax({
				url:window._server+'/common/loadXml',
				async:false,
				type:'POST',
				data:{files:file},
				error:function(response){
					if(response && response.responseText){
						MsgBox.alert("<span style='color: red'>加载文件失败："+response.responseText+"</span>");
					}else{
						MsgBox.alert("<span style='color: red'>加载文件失败,服务端出错</span>");
					}
				},
				success:function(data){
					var table=data[0];
					if(!table){
						MsgBox.alert("<span style='color: red'>文件内容不是交叉决策表，无法编辑</span>");
						return;
					}
					self.remark.setData(table["remark"]);
					var salience=table["salience"];
					if(salience){
						self.addProperty(new urule.RuleProperty(self,"salience",salience,1));
					}
					var effectiveDate=table["effectiveDate"];
					if(effectiveDate){
						self.addProperty(new urule.RuleProperty(self,"effective-date",effectiveDate,2));
					}
					var expiresDate=table["expiresDate"];
					if(expiresDate){
						self.addProperty(new urule.RuleProperty(self,"expires-date",expiresDate,2));
					}
					var enabled=table["enabled"];
					if(enabled!=null){
						self.addProperty(new urule.RuleProperty(self,"enabled",enabled,3));
					}
					var debug=table["debug"];
					if(debug!=null){
						self.addProperty(new urule.RuleProperty(self,"debug",debug,3));
					}
					$.each(table.libraries||[],function(index,library){
						switch(library.type){
							case "Constant":
								constantLibraries.push(library.path);
								break;
							case "Action":
								actionLibraries.push(library.path);
								break;
							case "Variable":
								variableLibraries.push(library.path);
								break;
							case "Parameter":
								parameterLibraries.push(library.path);
								break;
						}
					});
					//反序列化后的行维度只存了变量名，界面上显示标签需要把"参数"分类归一化
					self.crossTable=table;
					normalizeDimension(table.rowVariable);
					normalizeDimension(table.columnVariable);
					normalizeDimension(table.assignVariable);
					refreshActionLibraries();
					refreshConstantLibraries();
					refreshVariableLibraries();
					refreshParameterLibraries();
					refreshFunctionLibraries();
					self.refreshDimensionLabels();
				}
			});

			/**
			 * 文件里 var-category 存的是中文"参数"，而内部与普通决策表一样用"parameter"标记参数分类，
			 * 这样保存时能统一还原成"参数"。
			 */
			function normalizeDimension(variable){
				if(variable && variable.variableCategory=="参数"){
					variable.variableCategory="parameter";
				}
			}
		}
	};
})();
