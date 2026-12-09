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
package com.bstek.urule.console.servlet.refactor;

import java.io.IOException;
import java.util.List;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import com.bstek.urule.Utils;
import com.bstek.urule.console.EnvironmentUtils;
import com.bstek.urule.console.User;
import com.bstek.urule.console.repository.RepositoryRefactor;
import com.bstek.urule.console.repository.RepositoryService;
import com.bstek.urule.console.servlet.RequestContext;
import com.bstek.urule.console.servlet.WriteJsonServletHandler;

/**
 * 重构入口。与 frame/fileRename 的区别是：fileRename 只移动节点本身，引用它的文件会立刻失效；
 * 本 handler 先同步改写项目内所有引用，再执行移动，因此重命名后知识包仍能正常构建。
 * URuleServlet 通过 getBeansOfType(ServletHandler.class) 按类型发现处理器，
 * 所以只要本类被注册成 bean，/urule/refactor 下的方法即自动可用，无需改 web 描述符。
 *
 * @author Jacky.gao
 * @since 2016年5月25日
 */
public class RefactorServletHandler extends WriteJsonServletHandler {
	private RepositoryService repositoryService;

	/**
	 * 与其他 handler 一致：URI 中 /refactor 后的那一段就是要调用的方法名。
	 * 本类不提供任何页面，无方法名时不渲染视图。
	 */
	@Override
	public void execute(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		String method = retriveMethod(req);
		if (method != null) {
			invokeMethod(method, req, resp);
		}
	}

	/**
	 * 文件、目录或项目重命名，并同步更新引用。
	 * 响应体为实际被改写的文件路径列表，前端可据此提示影响范围。
	 */
	public void refactorFile(HttpServletRequest req, HttpServletResponse resp) throws Exception {
		String path = decode(req.getParameter("path"));
		String newPath = decode(req.getParameter("newPath"));
		RepositoryRefactor refactor = newRefactor();
		//必须先改写引用再移动节点：移动后旧路径已不存在，引用文件里的内容无法再与源文件对应
		List<String> changed = refactor.refactorFilePath(path, newPath, currentUser(req));
		repositoryService.fileRename(path, newPath);
		writeObjectToJson(resp, changed);
	}

	/**
	 * 变量名、常量名、参数名重构。库文件中的定义与所有 import 了该库的规则文件一起改写。
	 */
	public void refactorName(HttpServletRequest req, HttpServletResponse resp) throws Exception {
		String libraryPath = decode(req.getParameter("libraryPath"));
		String oldName = decode(req.getParameter("oldName"));
		String newName = decode(req.getParameter("newName"));
		writeObjectToJson(resp, newRefactor().refactorName(libraryPath, oldName, newName, currentUser(req)));
	}

	/**
	 * 查询引用了指定路径且包含指定文本的文件，供前端在执行重构前预览影响范围。
	 */
	public void searchReferences(HttpServletRequest req, HttpServletResponse resp) throws Exception {
		String path = decode(req.getParameter("path"));
		String searchText = decode(req.getParameter("searchText"));
		resp.setHeader("Cache-Control", "no-store");
		writeObjectToJson(resp, newRefactor().getReferenceFiles(repositoryService.getRootNode(), path, searchText));
	}

	private RepositoryRefactor newRefactor() {
		//RepositoryRefactor 只持有仓库服务的引用，无状态，按请求创建即可，不必注册成 bean
		return new RepositoryRefactor(repositoryService);
	}

	private String decode(String value) {
		return Utils.decodeURL(value);
	}

	private User currentUser(HttpServletRequest req) {
		return EnvironmentUtils.getLoginUser(new RequestContext(req, null));
	}

	@Override
	public String url() {
		return "/refactor";
	}

	public void setRepositoryService(RepositoryService repositoryService) {
		this.repositoryService = repositoryService;
	}
}
