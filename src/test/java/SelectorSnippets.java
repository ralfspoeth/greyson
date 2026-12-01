/*
 * The source of the {@snippet} regions in Selector's documentation.
 * See PointerSnippets for why these live in a compiled file.
 *
 *     mvn -q compile
 *     java -ea -cp target/classes src/test/java/SelectorSnippets.java
 */

import io.github.ralfspoeth.json.Greyson;
import io.github.ralfspoeth.json.data.Basic;
import io.github.ralfspoeth.json.data.JsonObject;
import io.github.ralfspoeth.json.query.Pointer;
import io.github.ralfspoeth.json.query.Selector;
import io.github.ralfspoeth.json.query.Shape;

import java.io.IOException;
import java.io.Reader;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

void main() throws IOException {

    // ---- the class-level pipeline ---------------------------------

    var src = """
            [{"address": {"city": "London"}}, {"addr": "Bletchley"}, 42]""";

    // @start region="pipeline"
    var addresses = Greyson.readValue(Reader.of(src)).stream()
            .flatMap(Selector.all())                // fan out an array, or accept a single value
            .flatMap(Selector.objects())            // keep only JSON objects
            .flatMap(Selector.regex("addr(ess)?"))  // and only their address-ish members
            .toList();
    // @end region="pipeline"

    assert addresses.size() == 2 : addresses;   // the bare 42 contributes nothing

    // ---- regex ----------------------------------------------------

    // @start region="regex"
    // given
    var o = new JsonObject(Map.of("a1", Basic.of(1), "a2", Basic.of(2), "b", Basic.of(3)));

    // when
    var aN = Selector.regex("a[0-9]");   // a0, a1, a2, ..., a9, but not b

    // then -- a Set, because member order is unspecified: this streams the
    // matching members, it does not sort them
    var matched = Stream.of(o).flatMap(aN).collect(Collectors.toSet());
    assert matched.equals(Set.of(Basic.of(1), Basic.of(2)));
    // @end region="regex"

    // ---- point ----------------------------------------------------

    var users = Greyson.readValue(Reader.of("""
            [{"name": "Ada", "email": "ada@example.com"},
             {"name": "Grace"},
             {"name": "Alan", "email": "alan@example.com"}]""")).orElseThrow();

    // @start region="point"
    // From an array of user objects, pull out every "email" that is present.
    var emails = Selector.all().point(Pointer.self().member("email"));
    Stream.of(users).flatMap(emails).forEach(IO::println);
    // @end region="point"

    assert Stream.of(users).flatMap(emails).count() == 2 : "Grace has no email";

    // ---- presentValues --------------------------------------------

    var doc = Greyson.readValue(Reader.of("""
            {"sessions": [{"id": "a7"}, {"id": "b3"}, {"note": "no id here"}]}""")).orElseThrow();

    // @start region="presentValues"
    // every session's "id" string, absent ones skipped
    var ids = Pointer.parse("sessions").select(Selector.all())
            .presentValues(s -> Pointer.parse("id").stringValue(s));
    Stream.of(doc).flatMap(ids).forEach(IO::println);
    // @end region="presentValues"

    assert Stream.of(doc).flatMap(ids).toList().equals(List.of("a7", "b3"))
            : "array order is specified, unlike member order";

    // ---- where ----------------------------------------------------

    var instruments = Greyson.readValue(Reader.of("""
            [{"isin": "US0378331005", "ccy": "USD"},
             {"isin": "DE0007164600", "ccy": 978},
             {"ccy": "GBP"}]""")).orElseThrow();

    // @start region="where"
    // every element that is an object with a string "isin" and a string "ccy"
    var wellFormed = Selector.all().where(
            Shape.member("isin", Shape.string())
                    .and(Shape.member("ccy", Shape.string())));
    Stream.of(instruments).flatMap(wellFormed).forEach(IO::println);
    // @end region="where"

    assert Stream.of(instruments).flatMap(wellFormed).count() == 1
            : "a numeric ccy and a missing isin are both filtered out";
}
