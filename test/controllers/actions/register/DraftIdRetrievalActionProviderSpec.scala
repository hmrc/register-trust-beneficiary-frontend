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

package controllers.actions.register

import base.SpecBase
import cats.data.EitherT
import errors.{ServerError, TrustErrors}
import models.UserAnswers
import models.requests.IdentifierRequest
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{verify, when}
import play.api.mvc.Results.Ok
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.RegistrationsRepository
import uk.gov.hmrc.auth.core.{AffinityGroup, Enrolments}
import uk.gov.hmrc.http.HeaderCarrier

import scala.concurrent.{ExecutionContext, Future}

class DraftIdRetrievalActionProviderSpec extends SpecBase {

  private class Fixture {

    val repository = mock[RegistrationsRepository]

    val provider = new DraftIdDataRetrievalActionProviderImpl(
      repository,
      ExecutionContext.parasitic
    )

    val action = provider(draftId)

    val request = IdentifierRequest(
      FakeRequest(),
      userInternalId,
      AffinityGroup.Organisation,
      Enrolments(Set.empty)
    )

    def stubRepository(
      result: Either[TrustErrors, Option[UserAnswers]]
    ): Unit =

      when(
        repository.get(any[String]())(using
          any[HeaderCarrier]()
        )
      ).thenReturn(
        EitherT[Future, TrustErrors, Option[UserAnswers]](
          Future.successful(result)
        )
      )

  }

  "DraftIdDataRetrievalActionProviderImpl" must {

    "create a DraftIdDataRetrievalAction" in {

      val fixture = new Fixture

      fixture.provider(draftId) mustBe
        a[DraftIdDataRetrievalAction]
    }
  }

  "DraftIdDataRetrievalAction" must {

    "retrieve existing user answers" in {

      val fixture = new Fixture

      fixture.stubRepository(
        Right(Some(emptyUserAnswers))
      )

      val result = fixture.action.invokeBlock(
        fixture.request,
        request => {

          request.userAnswers   mustBe Some(emptyUserAnswers)
          request.internalId    mustBe userInternalId
          request.affinityGroup mustBe AffinityGroup.Organisation
          request.enrolments    mustBe fixture.request.enrolments
          request.agentARN      mustBe None
          request.request       mustBe fixture.request.request

          Future.successful(Ok)
        }
      )

      status(result) mustBe OK

      verify(fixture.repository).get(
        org.mockito.ArgumentMatchers.eq(draftId)
      )(using any[HeaderCarrier]())
    }

    "continue with no user answers when the repository returns None" in {

      val fixture = new Fixture

      fixture.stubRepository(Right(None))

      val result = fixture.action.invokeBlock(
        fixture.request,
        request => {

          request.userAnswers mustBe None

          Future.successful(Ok)
        }
      )

      status(result) mustBe OK
    }

    "continue with no user answers when the repository returns an error" in {

      val fixture = new Fixture

      fixture.stubRepository(Left(ServerError()))

      val result = fixture.action.invokeBlock(
        fixture.request,
        request => {

          request.userAnswers mustBe None

          Future.successful(Ok)
        }
      )

      status(result) mustBe OK
    }

    "preserve agent details when retrieving user answers" in {

      val fixture = new Fixture

      fixture.stubRepository(
        Right(Some(emptyUserAnswers))
      )

      val agentRequest = IdentifierRequest(
        FakeRequest(),
        userInternalId,
        AffinityGroup.Agent,
        Enrolments(Set.empty),
        Some("AARN1234567")
      )

      val result = fixture.action.invokeBlock(
        agentRequest,
        request => {

          request.affinityGroup mustBe AffinityGroup.Agent
          request.agentARN      mustBe Some("AARN1234567")
          request.userAnswers   mustBe Some(emptyUserAnswers)

          Future.successful(Ok)
        }
      )

      status(result) mustBe OK
    }

    "use the default session ID when no session ID is available" in {

      val fixture = new Fixture

      fixture.stubRepository(Right(None))

      val result = fixture.action.invokeBlock(
        fixture.request,
        request => {

          request.sessionId mustBe "No Session ID available"

          Future.successful(Ok)
        }
      )

      status(result) mustBe OK
    }
  }

}
