/*
 * Copyright 2026 HM Revenue & Customs
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package controllers.filters

import base.SpecBase
import handlers.ErrorHandler
import models.UserAnswers
import models.requests.RegistrationDataRequest
import org.mockito.ArgumentMatchers.{eq as eqTo, *}
import org.mockito.Mockito.{verify, verifyNoInteractions, when}
import play.api.libs.json.{JsPath, Json}
import play.api.mvc.RequestHeader
import play.api.mvc.Results.{NotFound, Ok}
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import queries.Gettable
import uk.gov.hmrc.auth.core.{AffinityGroup, Enrolments}

import scala.concurrent.{ExecutionContext, Future}

class IndexActionFilterProviderSpec extends SpecBase {

  private val entity = new Gettable[List[String]] {
    override def path: JsPath = JsPath \ "entities"
  }

  private val populatedUserAnswers = emptyUserAnswers.copy(
    data = Json.obj(
      "entities" -> Json.arr("Beneficiary 1", "Beneficiary 2")
    )
  )

  private def buildRequest(userAnswers: UserAnswers) =
    RegistrationDataRequest(
      request = FakeRequest(),
      internalId = userInternalId,
      sessionId = "sessionId",
      userAnswers = userAnswers,
      affinityGroup = AffinityGroup.Organisation,
      enrolments = Enrolments(Set.empty)
    )

  private class Fixture {

    val mockErrorHandler: ErrorHandler = mock[ErrorHandler]

    val provider = new IndexActionFilterProvider(
      ExecutionContext.parasitic,
      mockErrorHandler
    )

    def stubNotFound(): Unit = {
      when(
        mockErrorHandler.onClientError(
          any[RequestHeader](),
          eqTo(NOT_FOUND),
          any[String]()
        )
      ).thenReturn(Future.successful(NotFound))
    }
  }

  "IndexActionFilterProvider" must {

    "create an IndexActionFilter" in {

      val fixture = new Fixture

      val result = fixture.provider(0, entity)

      result mustBe a[IndexActionFilter[?]]
    }
  }

  "IndexActionFilter" must {

    "continue processing when the index is zero" in {

      val fixture = new Fixture
      val request = buildRequest(populatedUserAnswers)

      val action = fixture.provider(0, entity)

      val result = action.invokeBlock(
        request,
        filteredRequest => {
          filteredRequest mustBe request
          Future.successful(Ok)
        }
      )

      status(result) mustBe OK

      verifyNoInteractions(fixture.mockErrorHandler)
    }

    "continue processing when the index is within the entity list" in {

      val fixture = new Fixture
      val request = buildRequest(populatedUserAnswers)

      val action = fixture.provider(1, entity)

      val result = action.invokeBlock(
        request,
        _ => Future.successful(Ok)
      )

      status(result) mustBe OK

      verifyNoInteractions(fixture.mockErrorHandler)
    }

    "continue processing when the index equals the entity list size" in {

      val fixture = new Fixture
      val request = buildRequest(populatedUserAnswers)

      val action = fixture.provider(2, entity)

      val result = action.invokeBlock(
        request,
        _ => Future.successful(Ok)
      )

      status(result) mustBe OK

      verifyNoInteractions(fixture.mockErrorHandler)
    }

    "return Not Found when the index is negative" in {

      val fixture = new Fixture
      fixture.stubNotFound()

      val request = buildRequest(populatedUserAnswers)

      val action = fixture.provider(-1, entity)

      val result = action.invokeBlock(
        request,
        _ => fail("The action block should not be invoked")
      )

      status(result) mustBe NOT_FOUND

      verify(fixture.mockErrorHandler).onClientError(
        eqTo(request: RequestHeader),
        eqTo(NOT_FOUND),
        any[String]()
      )
    }

    "return Not Found when the index exceeds the entity list size" in {

      val fixture = new Fixture
      fixture.stubNotFound()

      val request = buildRequest(populatedUserAnswers)

      val action = fixture.provider(3, entity)

      val result = action.invokeBlock(
        request,
        _ => fail("The action block should not be invoked")
      )

      status(result) mustBe NOT_FOUND

      verify(fixture.mockErrorHandler).onClientError(
        eqTo(request: RequestHeader),
        eqTo(NOT_FOUND),
        any[String]()
      )
    }

    "continue processing when no entities exist and the index is zero" in {

      val fixture = new Fixture
      val request = buildRequest(emptyUserAnswers)

      val action = fixture.provider(0, entity)

      val result = action.invokeBlock(
        request,
        _ => Future.successful(Ok)
      )

      status(result) mustBe OK

      verifyNoInteractions(fixture.mockErrorHandler)
    }

    "return Not Found when no entities exist and the index is greater than zero" in {

      val fixture = new Fixture
      fixture.stubNotFound()

      val request = buildRequest(emptyUserAnswers)

      val action = fixture.provider(1, entity)

      val result = action.invokeBlock(
        request,
        _ => fail("The action block should not be invoked")
      )

      status(result) mustBe NOT_FOUND

      verify(fixture.mockErrorHandler).onClientError(
        eqTo(request: RequestHeader),
        eqTo(NOT_FOUND),
        any[String]()
      )
    }

    "continue processing when the entity list is empty and the index is zero" in {

      val fixture = new Fixture

      val userAnswers = emptyUserAnswers.copy(
        data = Json.obj("entities" -> Json.arr())
      )

      val request = buildRequest(userAnswers)

      val action = fixture.provider(0, entity)

      val result = action.invokeBlock(
        request,
        _ => Future.successful(Ok)
      )

      status(result) mustBe OK

      verifyNoInteractions(fixture.mockErrorHandler)
    }

    "return Not Found when the entity list is empty and the index is greater than zero" in {

      val fixture = new Fixture
      fixture.stubNotFound()

      val userAnswers = emptyUserAnswers.copy(
        data = Json.obj("entities" -> Json.arr())
      )

      val request = buildRequest(userAnswers)

      val action = fixture.provider(1, entity)

      val result = action.invokeBlock(
        request,
        _ => fail("The action block should not be invoked")
      )

      status(result) mustBe NOT_FOUND
    }

    "treat invalid entity JSON as an empty list and allow index zero" in {

      val fixture = new Fixture

      val userAnswers = emptyUserAnswers.copy(
        data = Json.obj("entities" -> "invalid JSON")
      )

      val request = buildRequest(userAnswers)

      val action = fixture.provider(0, entity)

      val result = action.invokeBlock(
        request,
        _ => Future.successful(Ok)
      )

      status(result) mustBe OK

      verifyNoInteractions(fixture.mockErrorHandler)
    }

    "return Not Found when entity JSON is invalid and the index is greater than zero" in {

      val fixture = new Fixture
      fixture.stubNotFound()

      val userAnswers = emptyUserAnswers.copy(
        data = Json.obj("entities" -> "invalid JSON")
      )

      val request = buildRequest(userAnswers)

      val action = fixture.provider(1, entity)

      val result = action.invokeBlock(
        request,
        _ => fail("The action block should not be invoked")
      )

      status(result) mustBe NOT_FOUND
    }
  }
}
