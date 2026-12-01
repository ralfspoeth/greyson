/*
 * The source of the {@snippet} regions in Pointer's documentation.
 *
 * Inline {@snippet} bodies are plain text -- javadoc never compiles them --
 * which is how Pointer's class documentation came to show
 * Greyson.readValue(aString) (it takes a Reader), parse("2/aa") (the index
 * marker is "[2]"), and stream().flatMap(p) (a Pointer answers with an
 * Optional, not a Stream). Quoting regions from a real file hands that job
 * to the compiler.
 *
 * The assertions are the part the compiler cannot check. Nothing runs this
 * file, so they only fire when you do:
 *
 *     mvn -q compile
 *     java -ea -cp target/classes src/test/java/PointerSnippets.java
 */

import io.github.ralfspoeth.json.Greyson;
import io.github.ralfspoeth.json.data.JsonArray;
import io.github.ralfspoeth.json.data.JsonBoolean;
import io.github.ralfspoeth.json.data.JsonValue;
import io.github.ralfspoeth.json.query.Pointer;

import java.io.IOException;
import java.io.Reader;
import java.util.List;

void main() throws IOException {

    // ---- parsing a path -------------------------------------------

    // @start region="parse"
    // five elements: two numbers and three objects
    var given = """
            [1, 2, {"aa": true}, {"xy": 5, "ab": 2}, {"ac": 3}]""";

    var doc = Greyson.readValue(Reader.of(given)).orElseThrow();

    // the element at index 2, then its "aa" member
    var p = Pointer.parse("[2]/aa");

    JsonValue found = p.require(doc);
    // @end region="parse"

    assert found.equals(JsonBoolean.TRUE) : found;
    assert Pointer.parse("[9]/aa").apply(doc).isEmpty() : "out of range should not resolve";

    // ---- the same path, built fluently ----------------------------

    // @start region="fluent"
    var q = Pointer.self().index(2).member("aa");
    // @end region="fluent"

    // the two spellings address the same location
    assert q.apply(doc).equals(p.apply(doc)) : q + " vs " + p;

    // ---- in a stream pipeline -------------------------------------

    var people = (JsonArray) Greyson.readValue(Reader.of("""
            [{"name": "Ada",   "address": {"city": "London"}},
             {"name": "Grace"},
             {"name": "Alan",  "address": {"city": "Wilmslow"}}]""")).orElseThrow();

    // @start region="inStream"
    var cityPtr = Pointer.parse("address/city");

    List<JsonValue> cities = people.elements()
            .stream()
            .flatMap(cityPtr.selector())  // @highlight substring="cityPtr.selector()"
            .toList();
    // the person with no address contributes nothing, rather than a null
    // or an exception
    // @end region="inStream"

    assert cities.size() == 2 : cities;

    IO.println(found);
    IO.println(cities);
}
