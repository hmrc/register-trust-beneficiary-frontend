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
import models.requests.OptionalRegistrationDataRequest
import play.api.mvc.Results.Ok
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import uk.gov.hmrc.auth.core.{AffinityGroup, Enrolments}

import scala.concurrent.{ExecutionContext, Future}

class RegistrationDataRequiredActionSpec extends SpecBase {

  private given ec: ExecutionContext =
    ExecutionContext.parasitic

  private val action = new RegistrationDataRequiredActionImpl(ec)

  "RegistrationDataRequiredAction" must {

    "continue processing when user answers are available" in {

      val request = OptionalRegistrationDataRequest(
        request = FakeRequest(),
        internalId = userInternalId,
        sessionId = "sessionId",
        userAnswers = Some(emptyUserAnswers),
        affinityGroup = AffinityGroup.Organisation,
        enrolments = Enrolments(Set.empty)
      )

      val result = action.invokeBlock(
        request,
        registrationRequest => {

          registrationRequest.userAnswers mustBe emptyUserAnswers
          registrationRequest.internalId  mustBe userInternalId
          registrationRequest.sessionId   mustBe "sessionId"

          registrationRequest.affinityGroup mustBe
            AffinityGroup.Organisation

          registrationRequest.enrolments mustBe request.enrolments
          registrationRequest.agentARN   mustBe None
          registrationRequest.request    mustBe request.request

          Future.successful(Ok)
        }
      )

      status(result).mustBe(OK)
    }

    "redirect to SessionExpiredController when user answers are missing" in {

      val request = OptionalRegistrationDataRequest(
        request = FakeRequest(),
        internalId = userInternalId,
        sessionId = "sessionId",
        userAnswers = None,
        affinityGroup = AffinityGroup.Organisation,
        enrolments = Enrolments(Set.empty)
      )

      val result = action.invokeBlock(
        request,
        _ => fail("The action block should not be invoked")
      )

      status(result).mustBe(SEE_OTHER)

      redirectLocation(result).value.mustBe(
        controllers.routes.SessionExpiredController.onPageLoad.url
      )
    }

    "preserve the agent ARN when transforming an agent request" in {

      val request = OptionalRegistrationDataRequest(
        request = FakeRequest(),
        internalId = userInternalId,
        sessionId = "sessionId",
        userAnswers = Some(emptyUserAnswers),
        affinityGroup = AffinityGroup.Agent,
        enrolments = Enrolments(Set.empty),
        agentARN = Some("AARN1234567")
      )

      val result = action.invokeBlock(
        request,
        registrationRequest => {

          registrationRequest.affinityGroup mustBe
            AffinityGroup.Agent

          registrationRequest.agentARN mustBe
            Some("AARN1234567")

          registrationRequest.userAnswers mustBe emptyUserAnswers
          registrationRequest.internalId  mustBe request.internalId
          registrationRequest.sessionId   mustBe request.sessionId
          registrationRequest.enrolments  mustBe request.enrolments

          Future.successful(Ok)
        }
      )

      status(result).mustBe(OK)
    }
  }

}
