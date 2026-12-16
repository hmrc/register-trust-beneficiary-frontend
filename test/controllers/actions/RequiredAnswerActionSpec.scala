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

package controllers.actions

import base.SpecBase
import models.UserAnswers
import models.requests.RegistrationDataRequest
import play.api.libs.json.{JsPath, Json}
import play.api.mvc.Call
import play.api.mvc.Results.Ok
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import queries.Gettable
import uk.gov.hmrc.auth.core.{AffinityGroup, Enrolments}

import scala.concurrent.{ExecutionContext, Future}

class RequiredAnswerActionSpec extends SpecBase {

  private given ec: ExecutionContext =
    ExecutionContext.parasitic

  private val answer = new Gettable[String] {
    override def path: JsPath = JsPath \ "requiredAnswer"
  }

  private val provider = new RequiredAnswerActionProvider(ec)

  private def buildRequest(userAnswers: UserAnswers) =
    RegistrationDataRequest(
      request = FakeRequest(),
      internalId = userInternalId,
      sessionId = "sessionId",
      userAnswers = userAnswers,
      affinityGroup = AffinityGroup.Organisation,
      enrolments = Enrolments(Set.empty)
    )

  "RequiredAnswerAction" must {

    "continue processing when the required answer exists" in {

      val userAnswers = emptyUserAnswers.copy(
        data = Json.obj("requiredAnswer" -> "Test answer")
      )

      val request = buildRequest(userAnswers)

      val action = provider(RequiredAnswer(answer))

      val result = action.invokeBlock(
        request,
        refinedRequest => {
          refinedRequest mustBe request
          Future.successful(Ok)
        }
      )

      status(result).mustBe(OK)
    }

    "redirect to SessionExpiredController when the required answer is missing" in {

      val request = buildRequest(emptyUserAnswers)

      val action = provider(RequiredAnswer(answer))

      val result = action.invokeBlock(
        request,
        _ => fail("The action block should not be invoked")
      )

      status(result).mustBe(SEE_OTHER)

      redirectLocation(result).value.mustBe(
        controllers.routes.SessionExpiredController.onPageLoad.url
      )
    }

    "redirect to the supplied redirect page when the required answer is missing" in {

      val request = buildRequest(emptyUserAnswers)

      val redirect = Call("GET", "/custom-redirect")

      val action = provider(
        RequiredAnswer(answer, redirect)
      )

      val result = action.invokeBlock(
        request,
        _ => fail("The action block should not be invoked")
      )

      status(result).mustBe(SEE_OTHER)
      redirectLocation(result).value.mustBe(redirect.url)
    }

    "redirect when the required answer has an invalid JSON type" in {

      val userAnswers = emptyUserAnswers.copy(
        data = Json.obj("requiredAnswer" -> 123)
      )

      val request = buildRequest(userAnswers)

      val action = provider(RequiredAnswer(answer))

      val result = action.invokeBlock(
        request,
        _ => fail("The action block should not be invoked")
      )

      status(result).mustBe(SEE_OTHER)

      redirectLocation(result).value.mustBe(
        controllers.routes.SessionExpiredController.onPageLoad.url
      )
    }
  }

}
