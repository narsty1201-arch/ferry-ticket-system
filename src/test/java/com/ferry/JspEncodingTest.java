package com.ferry;

import org.junit.Test;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** 防止 JSP 片段因缺少编码声明而把中文渲染成乱码。 */
public class JspEncodingTest {
    private static final Path WEBAPP = Paths.get("src", "main", "webapp");

    @Test
    public void jspFragmentsDeclareUtf8AndAllPagesAreValidUtf8() throws IOException {
        assertTrue("未找到 Web 源码目录：" + WEBAPP.toAbsolutePath(),
                Files.isDirectory(WEBAPP));

        try (Stream<Path> files = Files.walk(WEBAPP)) {
            List<Path> pages = files
                    .filter(Files::isRegularFile)
                    .filter(path -> path.toString().endsWith(".jsp")
                            || path.toString().endsWith(".jspf"))
                    .collect(Collectors.toList());
            assertFalse("未找到 JSP 文件", pages.isEmpty());

            for (Path page : pages) {
                String source = decodeUtf8(page);
                if (page.toString().endsWith(".jspf")) {
                    assertTrue("JSP 片段缺少 UTF-8 编码声明：" + page,
                            source.contains("pageEncoding=\"UTF-8\""));
                }
            }
        }
    }

    private String decodeUtf8(Path path) throws IOException {
        try {
            return StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(Files.readAllBytes(path)))
                    .toString();
        } catch (CharacterCodingException e) {
            throw new AssertionError("文件不是合法 UTF-8：" + path, e);
        }
    }
}
