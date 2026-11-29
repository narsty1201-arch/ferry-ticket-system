package com.ferry;

import com.ferry.util.ParamUtil;
import org.junit.Test;

import javax.servlet.http.HttpServletRequest;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;

public class ParamUtilTest {

    @Test
    public void missingOrBlankParametersBecomeEmptyStrings() {
        Map<String, String> params = new HashMap<String, String>();
        params.put("blank", "   ");
        HttpServletRequest request = request(params);

        assertEquals("", ParamUtil.trim(request, "missing"));
        assertEquals("", ParamUtil.trim(request, "blank"));
        assertEquals("", ParamUtil.trim(null, "anything"));
    }

    @Test
    public void trimsAndNormalizesIdCardCase() {
        Map<String, String> params = new HashMap<String, String>();
        params.put("name", "  张三  ");
        params.put("idCard", " 11010119900101123x ");
        HttpServletRequest request = request(params);

        assertEquals("张三", ParamUtil.trim(request, "name"));
        assertEquals("11010119900101123X", ParamUtil.upperTrim(request, "idCard"));
    }

    private HttpServletRequest request(Map<String, String> params) {
        return (HttpServletRequest) Proxy.newProxyInstance(
                getClass().getClassLoader(), new Class<?>[]{HttpServletRequest.class},
                (proxy, method, args) -> {
                    if ("getParameter".equals(method.getName())) {
                        return params.get(String.valueOf(args[0]));
                    }
                    return null;
                });
    }
}
