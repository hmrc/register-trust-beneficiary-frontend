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

package repositories

import base.SpecBase
import cats.data.EitherT
import config.FrontendAppConfig
import connectors.SubmissionDraftConnector
import errors.{ServerError, TrustErrors}
import models.*
import org.mockito.ArgumentMatchers.{eq as eqTo, *}
import org.mockito.Mockito.{verify, when}
import play.api.libs.json.*
import uk.gov.hmrc.http.HeaderCarrier

import java.time.LocalDateTime
import scala.concurrent.{ExecutionContext, Future}

class DefaultRegistrationsRepositorySpec extends SpecBase {

  private class Fixture {

    val connector = mock[SubmissionDraftConnector]
    val factory   = mock[SubmissionSetFactory]
    val config    = injector.instanceOf[FrontendAppConfig]

    val repository = new DefaultRegistrationsRepository(
      connector,
      config,
      factory
    )(using ExecutionContext.parasitic)

    def stubGet(
      section: String,
      result: Either[TrustErrors, SubmissionDraftResponse]
    ): Unit =

      when(
        connector.getDraftSection(
          eqTo(draftId),
          eqTo(section)
        )(using any[HeaderCarrier](), any[ExecutionContext]())
      ).thenReturn(
        EitherT[Future, TrustErrors, SubmissionDraftResponse](
          Future.successful(result)
        )
      )

  }

  private def response(data: JsValue): SubmissionDraftResponse =
    SubmissionDraftResponse(
      LocalDateTime.of(2026, 1, 1, 12, 0),
      data,
      None
    )

  "DefaultRegistrationsRepository.get" must {

    "return user answers when valid JSON is returned" in {

      val fixture = new Fixture

      fixture.stubGet(
        fixture.config.repositoryKey,
        Right(response(Json.toJson(emptyUserAnswers)))
      )

      val result = fixture.repository.get(draftId).value.futureValue

      result mustBe Right(Some(emptyUserAnswers))
    }

    "return None when user answers JSON is invalid" in {

      val fixture = new Fixture

      fixture.stubGet(
        fixture.config.repositoryKey,
        Right(response(Json.obj("invalid" -> true)))
      )

      val result = fixture.repository.get(draftId).value.futureValue

      result mustBe Right(None)
    }

    "propagate an error returned by the connector" in {

      val fixture = new Fixture

      fixture.stubGet(
        fixture.config.repositoryKey,
        Left(ServerError())
      )

      val result = fixture.repository.get(draftId).value.futureValue

      result mustBe Left(ServerError())
    }
  }

  "DefaultRegistrationsRepository.getSettlorsAnswers" must {

    "return settlors answers when valid JSON is returned" in {

      val fixture = new Fixture

      val answers = ReadOnlyUserAnswers(
        Json.obj("name" -> "Test settlor")
      )

      fixture.stubGet(
        "settlors",
        Right(response(Json.toJson(answers)))
      )

      val result =
        fixture.repository
          .getSettlorsAnswers(draftId)
          .value
          .futureValue

      result mustBe Right(Some(answers))
    }

    "return None when settlors JSON is invalid" in {

      val fixture = new Fixture

      fixture.stubGet(
        "settlors",
        Right(response(Json.obj("invalid" -> true)))
      )

      val result =
        fixture.repository
          .getSettlorsAnswers(draftId)
          .value
          .futureValue

      result mustBe Right(None)
    }

    "propagate a connector error when retrieving settlors answers" in {

      val fixture = new Fixture

      fixture.stubGet(
        "settlors",
        Left(ServerError())
      )

      val result =
        fixture.repository
          .getSettlorsAnswers(draftId)
          .value
          .futureValue

      result mustBe Left(ServerError())
    }
  }

}
