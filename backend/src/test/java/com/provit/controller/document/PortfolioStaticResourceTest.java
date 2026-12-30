package com.provit.controller.document;

import static org.junit.Assert.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.springframework.mock.web.MockServletContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import com.provit.common.GlobalExceptionHandler;
import com.provit.common.resolver.LoginUserArgumentResolver;
import com.provit.config.WebConfig;

public class PortfolioStaticResourceTest {
    @Rule public TemporaryFolder directory = new TemporaryFolder();

    @EnableWebMvc
    static class MvcConfig { }

    @Test
    public void realResourceMappingsHideExistingPortfoliosAndPreservePostAndProfileImages() throws Exception {
        Path publicRoot = directory.newFolder("public").toPath();
        Files.write(Files.createDirectories(publicRoot.resolve("portfolio_uploadfile")).resolve("15.pdf"), new byte[] { 1 });
        Files.write(Files.createDirectories(publicRoot.resolve("post_uploadfile")).resolve("sample.png"), new byte[] { 2 });
        Files.write(Files.createDirectories(publicRoot.resolve("profile_uploadfile")).resolve("sample.png"), new byte[] { 3 });

        try (var context = new AnnotationConfigWebApplicationContext()) {
            context.setServletContext(new MockServletContext());
            context.register(MvcConfig.class, GlobalExceptionHandler.class);
            context.addBeanFactoryPostProcessor(factory -> factory.registerSingleton("webConfig",
                    new WebConfig(new LoginUserArgumentResolver(null, null), publicRoot.toString().replace('\\', '/'))));
            context.refresh();
            var mvc = MockMvcBuilders.webAppContextSetup(context).build();
            assertEquals(404, status(mvc, "/uploads/portfolio_uploadfile/15.pdf"));
            assertEquals(404, mvc.perform(head("/uploads/portfolio_uploadfile/15.pdf")).andReturn().getResponse().getStatus());
            assertEquals(404, status(mvc, "/uploads/profile_uploadfile/../portfolio_uploadfile/15.pdf"));
            assertEquals(200, status(mvc, "/uploads/post_uploadfile/sample.png"));
            assertEquals(200, status(mvc, "/uploads/profile_uploadfile/sample.png"));
        }
    }

    private int status(MockMvc mvc, String path) throws Exception {
        return mvc.perform(get(path)).andReturn().getResponse().getStatus();
    }
}
