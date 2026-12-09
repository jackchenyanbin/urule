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
package com.bstek.urule.console.servlet;

import java.io.IOException;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.zip.GZIPOutputStream;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import com.bstek.urule.Configure;

/**
 * @author Jacky.gao
 * @since 2016年5月23日
 */
public abstract class WriteJsonServletHandler extends BaseServletHandler{
	//gzip 输出流的内部缓冲区大小，过小会因频繁 deflate 调用而变慢
	private static final int GZIP_BUFFER_SIZE=8192;
	protected void writeObjectToJson(HttpServletResponse resp,Object obj) throws ServletException, IOException{
		writeObjectToJson(resp,obj,false);
	}
	/**
	 * 将对象序列化为 JSON 写出到响应。
	 * 
	 * @param compress 是否以 gzip 压缩传输。压缩与否只改变传输编码，不改变 JSON 内容：
	 *            两种路径使用完全相同的 ObjectMapper 配置，客户端解压后得到逐字节等价的响应体。
	 *            调用方必须先通过 {@link #acceptGzip} 确认客户端支持，本方法拿不到请求对象，无法自行判断。
	 */
	protected void writeObjectToJson(HttpServletResponse resp,Object obj,boolean compress) throws ServletException, IOException{
		resp.setHeader("Access-Control-Allow-Origin", "*");
		resp.setContentType("text/json");
		resp.setCharacterEncoding("UTF-8");
		if(compress){
			//Content-Encoding 必须在获取输出流（即响应提交）之前设置，否则容器会忽略该头
			resp.setHeader("Content-Encoding", "gzip");
			//同一 URL 现在有两种表示，缓存与代理必须按 Accept-Encoding 区分
			resp.setHeader("Vary", "Accept-Encoding");
		}
		ObjectMapper mapper=new ObjectMapper();
		mapper.setSerializationInclusion(JsonInclude.Include.NON_NULL);
		mapper.configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS,false);
		mapper.setDateFormat(new SimpleDateFormat(Configure.getDateFormat()));
		OutputStream out = resp.getOutputStream();
		try {
			if(compress){
				//GZIPOutputStream 关闭时才会写入结束块与 CRC，因此必须在 mapper 写完之后关闭，
				//且关闭它即关闭底层响应流，不能再重复获取原始流
				out=new GZIPOutputStream(out,GZIP_BUFFER_SIZE);
			}
			mapper.writeValue(out, obj);
		} finally {
			out.flush();
			out.close();
		}
	}
	/**
	 * 判断客户端是否接受 gzip。只有请求头显式声明支持时才压缩，
	 * 以保证不支持压缩的老客户端（例如未设置 Accept-Encoding 的 HTTP 库）行为不变。
	 */
	protected boolean acceptGzip(HttpServletRequest req){
		String encoding=req.getHeader("Accept-Encoding");
		if(encoding==null){
			return false;
		}
		for(String item:encoding.split(",")){
			String name=item.trim();
			int semicolon=name.indexOf(';');
			if(semicolon>-1){
				name=name.substring(0,semicolon);
			}
			if(name.equalsIgnoreCase("gzip")){
				//q=0 表示客户端明确拒绝该编码
				return !item.contains("gzip=0");
			}
		}
		return false;
	}
}
