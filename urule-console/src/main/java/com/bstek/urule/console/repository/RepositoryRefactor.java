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
package com.bstek.urule.console.repository;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.jcr.Node;
import javax.jcr.NodeIterator;
import javax.jcr.RepositoryException;

import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.StringUtils;

import com.bstek.urule.RuleException;
import com.bstek.urule.console.User;
import com.bstek.urule.console.repository.model.FileType;

/**
 * @author Jacky.gao
 * @since 2016年5月25日
 */
public class RepositoryRefactor {
	/**
	 * 重构写回时给文件版本留下的备注，便于在版本列表里区分人工保存与重构改动。
	 */
	private static final String VERSION_COMMENT="重构时同步更新引用";
	private RepositoryService repositoryService;
	public RepositoryRefactor(RepositoryService repositoryService) {
		this.repositoryService=repositoryService;
	}
	
	public List<String> getReferenceFiles(Node rootNode,String path,String searchText) throws Exception{
		List<String> referenceFiles=new ArrayList<String>();
		List<String> files=getFiles(rootNode, path);
		for(String nodePath:files){
			InputStream inputStream=repositoryService.readFile(nodePath,null);
			try {
				String content = IOUtils.toString(inputStream,StandardCharsets.UTF_8);
				inputStream.close();
				boolean containPath=content.contains(path);
				boolean containText=content.contains(searchText);
				if(containPath && containText){
					referenceFiles.add(nodePath);
				}
			} catch (IOException e) {
				throw new RuleException(e);
			}
		}
		return referenceFiles;
	}
		
	public List<String> getFiles(Node rootNode,String path){
		String project=getProject(path);
		try{
			List<String> list=new ArrayList<String>();
			Node projectNode=rootNode.getNode(project);		
			buildPath(list, projectNode);
			return list;
		}catch(Exception ex){
			throw new RuleException(ex);
		}
	}
	private void buildPath(List<String> list, Node parentNode) throws RepositoryException {
		NodeIterator nodeIterator=parentNode.getNodes();
		while(nodeIterator.hasNext()){
			Node node=nodeIterator.nextNode();
			String nodePath=node.getPath();
			if(nodePath.endsWith(FileType.Ruleset.toString())){
				list.add(nodePath);
			}else if(nodePath.endsWith(FileType.UL.toString())){
				list.add(nodePath);
			}else if(nodePath.endsWith(FileType.DecisionTable.toString())){
				list.add(nodePath);
			}else if(nodePath.endsWith(FileType.ScriptDecisionTable.toString())){
				list.add(nodePath);
			}else if(nodePath.endsWith(FileType.DecisionTree.toString())){
				list.add(nodePath);					
			}else if(nodePath.endsWith(FileType.RuleFlow.toString())){
				list.add(nodePath);					
			}
			buildPath(list,node);
		}
	}
	
	private String getProject(String path){
		if(path.startsWith("/")){
			path=path.substring(1);
		}
		int pos=path.indexOf("/");
		return path.substring(0,pos);
	}

	/**
	 * 文件、目录或项目重命名时同步更新引用：把同一项目内所有文件中出现的旧路径替换为新路径。
	 * 与 {@link #getReferenceFiles} 只扫描规则文件不同，这里必须遍历全部文件节点，
	 * 因为库文件之间会相互 import，知识包定义文件（___res__package__file__）里也直接保存了 jcr: 路径，
	 * 漏改任何一处都会让引用指向不存在的路径，表现为构建知识包时才报错。
	 *
	 * @param oldPath 现路径，形如 /project/dir/name.rs.xml
	 * @param newPath 新路径，在同一项目内
	 * @return 实际发生改动的文件路径
	 */
	public List<String> refactorFilePath(String oldPath,String newPath,User user) throws Exception{
		if(StringUtils.isBlank(oldPath) || StringUtils.isBlank(newPath)){
			throw new RuleException("Both path and newPath are required for refactor.");
		}
		if(isProjectRootPath(oldPath) || isProjectRootPath(newPath)){
			//项目层级的改名需要跨全部项目扫描，还要同步 <rule-set package="..."> 这类不带路径分隔符的引用，
			//当前只实现了项目内的路径替换，在此直接拒绝，避免调用方以为已经改干净
			throw new RuleException("Refactor of a project node is not supported yet, only files and folders inside a project can be refactored.");
		}
		if(oldPath.equals(newPath)){
			return new ArrayList<String>();
		}
		String project=getProject(oldPath);
		if(!getProject(newPath).equals(project)){
			//当前实现只在项目范围内替换引用，跨项目重命名需要全库扫描，明确拒绝避免默默漏改
			throw new RuleException("Refactor can not move a file to another project.");
		}
		//目录与项目没有扩展名，其引用一定以“路径/”的形式出现，必须补上分隔符按前缀替换
		String search=isDirectory(oldPath) ? oldPath + "/" : oldPath;
		String replace=isDirectory(newPath) ? newPath + "/" : newPath;
		return replaceInProject(project,Pattern.compile(Pattern.quote(search)),Matcher.quoteReplacement(replace),null,user);
	}

	/**
	 * 变量名、常量名、参数名重构。只处理库文件本身以及 import 了该库的文件，
	 * 并且仅在标识符边界处替换（前后不是字母、数字、下划线），
	 * 以免把 amountTotal 这类同前缀名字或其他项目里无关的同名变量一并改掉。
	 *
	 * @param libraryPath 定义该名称的库文件路径，形如 /project/dir/name.vl.xml
	 * @return 实际发生改动的文件路径
	 */
	public List<String> refactorName(String libraryPath,String oldName,String newName,User user) throws Exception{
		if(StringUtils.isBlank(oldName) || StringUtils.isBlank(newName)){
			throw new RuleException("Both oldName and newName are required for refactor.");
		}
		if(oldName.equals(newName)){
			return new ArrayList<String>();
		}
		Pattern pattern=Pattern.compile("(?<![\\w$])" + Pattern.quote(oldName) + "(?![\\w$])");
		return replaceInProject(getProject(libraryPath),pattern,Matcher.quoteReplacement(newName),libraryPath,user);
	}

	/**
	 * @param restrictToReferencing 不为空时，只处理该库文件本身以及内容包含该路径的文件
	 */
	private List<String> replaceInProject(String project,Pattern pattern,String replacement,String restrictToReferencing,User user) throws Exception{
		Node rootNode=repositoryService.getRootNode();
		Node projectNode=rootNode.getNode(project);
		List<String> files=new ArrayList<String>();
		collectFileNodes(projectNode,files);
		List<String> changed=new ArrayList<String>();
		for(String filePath:files){
			String content=readContent(filePath);
			if(StringUtils.isBlank(content)){
				continue;
			}
			//注意：Node.getPath() 返回的是绝对路径，而 restrictToReferencing 来自前端，可能带也可能不带前导斜杠，
			//这里统一去掉前导斜杠再比较，否则库文件自身会被排除在替换范围之外
			if(restrictToReferencing!=null && !filePath.equals(restrictToReferencing)
					&& !filePath.equals(removeFirstSlash(restrictToReferencing))
					&& !content.contains(restrictToReferencing) && !content.contains(removeFirstSlash(restrictToReferencing))){
				continue;
			}
			Matcher matcher=pattern.matcher(content);
			if(!matcher.find()){
				continue;
			}
			String newContent=matcher.replaceAll(replacement);
			if(newContent.equals(content)){
				continue;
			}
			repositoryService.saveFile(filePath,newContent,false,VERSION_COMMENT,user);
			changed.add(filePath);
		}
		return changed;
	}

	/**
	 * 递归收集项目下的文件节点。以是否持有 _data 属性判断文件，
	 * 而不是看扩展名，因为之前只扫规则文件的写法会漏掉库文件与知识包定义文件。
	 */
	private void collectFileNodes(Node parentNode,List<String> paths) throws RepositoryException{
		NodeIterator nodeIterator=parentNode.getNodes();
		while(nodeIterator.hasNext()){
			Node node=nodeIterator.nextNode();
			if(node.hasProperty(BaseRepositoryService.DATA)){
				paths.add(node.getPath());
				//文件节点不需要再向下遍历，其子节点属于版本历史
				continue;
			}
			collectFileNodes(node,paths);
		}
	}

	private String readContent(String path) throws Exception{
		InputStream inputStream=repositoryService.readFile(path,null);
		try {
			return IOUtils.toString(inputStream,StandardCharsets.UTF_8);
		} finally {
			inputStream.close();
		}
	}

	private boolean isDirectory(String path){
		String name=path.substring(path.lastIndexOf("/")+1);
		return !name.contains(".");
	}

	/**
	 * 路径是否指向项目本身（形如 /projectName），这类节点没有目录层级，不能按路径前缀替换。
	 */
	private boolean isProjectRootPath(String path){
		return !removeFirstSlash(path).contains("/");
	}

	private String removeFirstSlash(String path){
		if(path.startsWith("/")){
			return path.substring(1);
		}
		return path;
	}
}
