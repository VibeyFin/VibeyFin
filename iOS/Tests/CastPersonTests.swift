import Shared
import XCTest
@testable import VibeyFin

final class CastPersonTests: XCTestCase {
    func testASeerrCastMemberKeepsItsTmdbIdAsTheIdThatOpensTheirPage() {
        let member: SeerrCastMember = SeerrCastMember(id: 71580, name: "Benedict Cumberbatch", character: "Sherlock Holmes", photoUrl: "https://image.tmdb.org/t/p/w185/b.jpg")

        let person: CastPerson = CastPerson(member)

        XCTAssertEqual(person.id, "71580")
        XCTAssertEqual(person.name, "Benedict Cumberbatch")
        XCTAssertEqual(person.role, "Sherlock Holmes")
        XCTAssertEqual(person.imageUrl, "https://image.tmdb.org/t/p/w185/b.jpg")
    }

    func testAPersonFoundBySearchHasNoRole() {
        let person: CastPerson = CastPerson(SeerrCastMember(id: 31, name: "Tom Hanks", character: nil, photoUrl: nil))

        XCTAssertNil(person.role)
        XCTAssertNil(person.imageUrl)
    }
}
