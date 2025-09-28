package net.minecraft.server.dialog.action;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import java.util.List;
import java.util.Map;
import net.minecraft.commands.functions.StringTemplate;

public class ParsedTemplate {

    public static final Codec<ParsedTemplate> CODEC = Codec.STRING.comapFlatMap(ParsedTemplate::parse, (parsedtemplate) -> {
        return parsedtemplate.raw;
    });
    public static final Codec<String> VARIABLE_CODEC = Codec.STRING.validate((s) -> {
        return StringTemplate.isValidVariableName(s) ? DataResult.success(s) : DataResult.error(() -> {
            return s + " is not a valid input name";
        });
    });
    private final String raw;
    private final StringTemplate parsed;

    private ParsedTemplate(String s, StringTemplate stringtemplate) {
        this.raw = s;
        this.parsed = stringtemplate;
    }

    private static DataResult<ParsedTemplate> parse(String s) {
        StringTemplate stringtemplate;

        try {
            stringtemplate = StringTemplate.fromString(s);
        } catch (Exception exception) {
            return DataResult.error(() -> {
                return "Failed to parse template " + s + ": " + exception.getMessage();
            });
        }

        return DataResult.success(new ParsedTemplate(s, stringtemplate));
    }

    public String instantiate(Map<String, String> map) {
        List<String> list = this.parsed.variables().stream().map((s) -> {
            return (String) map.getOrDefault(s, "");
        }).toList();

        return this.parsed.substitute(list);
    }
}
