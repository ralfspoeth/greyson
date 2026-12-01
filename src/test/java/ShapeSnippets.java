/*
 * The source of the {@snippet} regions in Shape's documentation.
 * See PointerSnippets for why these live in a compiled file.
 *
 * The point here is narrower than compilation: almost every Shape example
 * quotes the violation message it produces, and those were written by hand.
 * Each region below is followed by an assertion on the exact text, so the
 * documented message and the produced one cannot drift apart.
 *
 *     mvn -q compile
 *     java -ea -cp target/classes src/test/java/ShapeSnippets.java
 */

import io.github.ralfspoeth.json.Greyson;
import io.github.ralfspoeth.json.data.Basic;
import io.github.ralfspoeth.json.data.JsonNumber;
import io.github.ralfspoeth.json.data.JsonValue;
import io.github.ralfspoeth.json.query.Shape;

import java.io.IOException;
import java.io.Reader;
import java.util.List;
import java.util.Map;

static JsonValue parse(String json) throws IOException {
    return Greyson.readValue(Reader.of(json)).orElseThrow();
}

static List<String> report(Shape shape, String json) throws IOException {
    return shape.violations(parse(json)).map(Shape.Violation::toString).toList();
}

void main() throws IOException {

    // ---- the class-level pair -------------------------------------

    var doc = parse("""
            {"isin": "US0378331005", "ccy": 978}""");
    var docs = parse("""
            [{"isin": "US0378331005", "ccy": "USD"},
             {"isin": "DE0007164600", "ccy": 978}]""");

    // @start region="violations"
    var shape = Shape.member("isin", Shape.string())
            .and(Shape.member("ccy", Shape.string()));

    shape.violations(doc).forEach(IO::println);
    // ccy: expected string, got number
    // @end region="violations"

    assert report(shape, """
            {"isin": "US0378331005", "ccy": 978}""")
            .equals(List.of("ccy: expected string, got number"));

    // @start region="predicate"
    var usable = docs.children().filter(shape.predicate()).toList();
    // @end region="predicate"

    assert usable.size() == 1 : usable;

    // ---- explain --------------------------------------------------

    // @start region="explain"
    Shape.member("isin", Shape.string()).and(Shape.member("ccy", Shape.string())).explain();
    // "isin": string and "ccy": string
    // @end region="explain"

    assert shape.explain().equals("\"isin\": string and \"ccy\": string") : shape.explain();

    // ---- or -------------------------------------------------------

    // @start region="or"
    var positions = Shape.member("positions", Shape.array().or(Shape.object()));
    // positions: expected (array or object), got string
    // @end region="or"

    assert report(positions, """
            {"positions": "none"}""")
            .equals(List.of("positions: expected (array or object), got string"));

    // ---- exact ----------------------------------------------------

    // @start region="exact"
    var jsonrpc = Shape.member("jsonrpc", Shape.exact(Basic.of("2.0")));
    // jsonrpc: expected "2.0", got "1.0"
    // @end region="exact"

    assert report(jsonrpc, """
            {"jsonrpc": "1.0"}""")
            .equals(List.of("jsonrpc: expected \"2.0\", got \"1.0\""));

    // ---- oneOf ----------------------------------------------------

    // @start region="oneOf"
    var ccy = Shape.member("ccy", Shape.oneOf("USD", "EUR", "GBP"));
    // ccy: expected one of "EUR", "GBP", "USD", got "usd"
    // @end region="oneOf"

    assert report(ccy, """
            {"ccy": "usd"}""")
            .equals(List.of("ccy: expected one of \"EUR\", \"GBP\", \"USD\", got \"usd\""));

    // ---- matching -------------------------------------------------

    // @start region="matching"
    var code = Shape.member("ccy", Shape.matching("[A-Z]{3}"));
    // ccy: expected a string matching /[A-Z]{3}/, got "usd"
    // @end region="matching"

    assert report(code, """
            {"ccy": "usd"}""")
            .equals(List.of("ccy: expected a string matching /[A-Z]{3}/, got \"usd\""));

    // ---- satisfying -----------------------------------------------

    // @start region="satisfying"
    var whole = Shape.satisfying("a whole number",
            v -> v instanceof JsonNumber(var n) && n.stripTrailingZeros().scale() <= 0);
    var id = Shape.optional("id", Shape.string().or(whole));
    // id: expected (string or a whole number), got number
    //   -- "or" reports at the choice point, naming the alternatives, rather
    //      than propagating the branch violations
    // @end region="satisfying"

    assert report(id, """
            {"id": 1.5}""")
            .equals(List.of("id: expected (string or a whole number), got number"))
            : report(id, "{\"id\": 1.5}");

    // ---- exactlyOne -----------------------------------------------

    var result = Shape.anything();
    var error = Shape.member("code", whole);

    // @start region="exactlyOne"
    var response = Shape.exactlyOne(Map.of("result", result, "error", error))
            .and(Shape.member("jsonrpc", Shape.exact(Basic.of("2.0"))));
    // <root>: expected exactly one of "error", "result", got none
    // <root>: expected exactly one of "error", "result", got "error", "result"
    // @end region="exactlyOne"

    assert report(response, """
            {"jsonrpc": "2.0"}""")
            .equals(List.of("<root>: expected exactly one of \"error\", \"result\", got none"));

    // ---- the JSON-RPC request -------------------------------------

    // @start region="request"
    var request = Shape.member("jsonrpc", Shape.string())
            .and(Shape.member("method", Shape.string()))
            .and(Shape.optional("id", Shape.string().or(Shape.number()).or(Shape.nul())))
            .and(Shape.optional("params", Shape.array().or(Shape.object())));
    // @end region="request"

    assert report(request, """
            {"jsonrpc": "2.0", "method": "subtract", "params": [42, 23], "id": 1}""").isEmpty();
    assert report(request, """
            {"jsonrpc": "2.0", "method": "update"}""").isEmpty();   // a notification
}
