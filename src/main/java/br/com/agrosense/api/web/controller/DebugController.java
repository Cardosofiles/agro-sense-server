package br.com.agrosense.api.web.controller;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Arrays;
import org.springframework.context.ApplicationContext;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/internal/debug")
@RequiredArgsConstructor
public class DebugController {

    private final ApplicationContext ctx;

    @GetMapping("/openapi")
    public ResponseEntity<String> generateOpenApiDebug() {
        StringBuilder out = new StringBuilder();
        String[] beanNames = ctx.getBeanDefinitionNames();
        for (String name : beanNames) {
            Object bean = ctx.getBean(name);
            String className = bean.getClass().getName();
            if (className.contains("OpenApi") || className.contains("OpenApiResource")) {
                out.append("Bean:").append(name).append(" -> ").append(className).append('\n');
                Method[] methods = bean.getClass().getMethods();
                for (Method m : methods) {
                    if (m.getName().toLowerCase().contains("openapi")
                            || m.getName().toLowerCase().contains("openapijson")
                            || m.getName().toLowerCase().contains("openapi3")) {
                        out.append(" Invoking: ").append(m.toString()).append('\n');
                        try {
                            Object res;
                            if (m.getParameterCount() == 0) {
                                res = m.invoke(bean);
                            } else {
                                // try with nulls for parameters
                                Object[] args = Arrays.stream(new Object[m.getParameterCount()])
                                        .map(x -> (Object) null).toArray();
                                res = m.invoke(bean, args);
                            }
                            out.append("  Result: ")
                                    .append(res == null ? "null" : res.getClass().getName())
                                    .append('\n');
                        } catch (InvocationTargetException ite) {
                            Throwable t = ite.getTargetException();
                            out.append("  Threw: ").append(t.getClass().getName()).append(" - ")
                                    .append(t.getMessage()).append('\n');
                            StringWriter sw = new StringWriter();
                            t.printStackTrace(new PrintWriter(sw));
                            out.append(sw.toString()).append('\n');
                        } catch (Exception e) {
                            out.append("  Reflection error: ").append(e.getClass().getName())
                                    .append(" - ").append(e.getMessage()).append('\n');
                        }
                    }
                }
            }
        }
        if (out.length() == 0)
            out.append("No OpenApi beans found in context.\n");
        return ResponseEntity.ok(out.toString());
    }
}
