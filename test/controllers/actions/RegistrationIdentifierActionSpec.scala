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
import config.FrontendAppConfig
import controllers.actions.register.RegistrationIdentifierAction
import models.requests.IdentifierRequest
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.when
import play.api.mvc.{Action, AnyContent, Results}
import play.api.test.Helpers.*
import uk.gov.hmrc.auth.core.*
import uk.gov.hmrc.auth.core.retrieve.{Retrieval, ~}

import scala.concurrent.Future

class RegistrationIdentifierActionSpec extends SpecBase {

  type RetrievalType =
    Option[String] ~ Option[AffinityGroup] ~ Enrolments

  val mockAuthConnector: AuthConnector = mock[AuthConnector]

  val appConfig: FrontendAppConfig =
    injector.instanceOf[FrontendAppConfig]

  override lazy val trustsAuth =
    new TrustsAuthorisedFunctions(mockAuthConnector, appConfig)

  private def authRetrievals(
                              affinityGroup: AffinityGroup,
                              enrolment: Enrolments
                            ) =
    Future.successful(
      new~(new~(Some("id"), Some(affinityGroup)), enrolment)
    )

  private val agentEnrolment = Enrolments(
    Set(
      Enrolment(
        "HMRC-AS-AGENT",
        List(EnrolmentIdentifier("AgentReferenceNumber", "SomeVal")),
        "Activated",
        None
      )
    )
  )

  private def identify: RegistrationIdentifierAction =
    new RegistrationIdentifierAction(
      injectedParsers,
      trustsAuth,
      appConfig
    )

  "invoking the IdentifyForRegistrations action builder" when {

    "passing a non authenticated request" must {

      "redirect to the login page" in {

        val application =
          applicationBuilder(userAnswers = None).build()

        running(application) {

          val fakeAction: Action[AnyContent] =
            identify(_ => Results.Ok)

          when(
            mockAuthConnector.authorise(
              any(),
              any[Retrieval[RetrievalType]]()
            )(using any(), any())
          ).thenReturn(Future.failed(BearerTokenExpired()))

          val result = fakeAction.apply(fakeRequest)

          status(result) mustBe SEE_OTHER

          redirectLocation(result).value mustBe
            trustsAuth.redirectToLogin.header.headers(LOCATION)
        }
      }
    }

    "passing an identifier request" must {

      "execute the body of the action" in {

        val application =
          applicationBuilder(userAnswers = None).build()

        running(application) {

          val fakeAction: Action[AnyContent] =
            identify { request =>

              request.identifier mustBe "id"
              request.affinityGroup mustBe AffinityGroup.Agent
              request.agentARN mustBe Some("SomeVal")
              request.enrolments mustBe agentEnrolment

              Results.Ok
            }

          val idRequest = IdentifierRequest(
            fakeRequest,
            "id",
            AffinityGroup.Agent,
            Enrolments(Set.empty[Enrolment])
          )

          when(
            mockAuthConnector.authorise(
              any(),
              any[Retrieval[RetrievalType]]()
            )(using any(), any())
          ).thenReturn(
            authRetrievals(AffinityGroup.Agent, agentEnrolment)
          )

          val result = fakeAction.apply(idRequest)

          status(result) mustBe OK
        }
      }
    }
  }

  "RegistrationIdentifierAction.invokeBlock" must {

    "execute the supplied block when the request is an IdentifierRequest" in {

      val idRequest = IdentifierRequest(
        fakeRequest,
        "id",
        AffinityGroup.Agent,
        agentEnrolment,
        Some("SomeVal")
      )

      val result = identify.invokeBlock(
        idRequest,
        request => {

          request mustBe idRequest
          request.identifier mustBe "id"
          request.affinityGroup mustBe AffinityGroup.Agent
          request.enrolments mustBe agentEnrolment
          request.agentARN mustBe Some("SomeVal")

          Future.successful(Results.Ok)
        }
      )

      status(result) mustBe OK
    }

    "redirect to login when the request is not an IdentifierRequest" in {

      val result = identify.invokeBlock(
        fakeRequest,
        _ => fail("The action block should not be invoked")
      )

      status(result) mustBe SEE_OTHER

      redirectLocation(result).value mustBe
        trustsAuth.redirectToLogin.header.headers(LOCATION)
    }
  }

  "RegistrationIdentifierAction.composeAction" must {

    "create an AffinityGroupIdentifierAction" in {

      val mockAction = mock[Action[AnyContent]]

      val result = identify.composeAction(mockAction)

      result mustBe a[AffinityGroupIdentifierAction[?]]
    }
  }
}
