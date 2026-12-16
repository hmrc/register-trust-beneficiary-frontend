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
import models.requests.IdentifierRequest
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.when
import play.api.mvc.{Action, AnyContent, DefaultActionBuilder, Results}
import play.api.test.Helpers.*
import uk.gov.hmrc.auth.core.*
import uk.gov.hmrc.auth.core.retrieve.{Retrieval, ~}
import uk.gov.hmrc.http.UnauthorizedException

import scala.concurrent.Future

class AffinityGroupIdentifierActionSpec extends SpecBase {

  type RetrievalType = Option[String] ~ Option[AffinityGroup] ~ Enrolments

  val mockAuthConnector: AuthConnector    = mock[AuthConnector]
  val appConfig: FrontendAppConfig        = injector.instanceOf[FrontendAppConfig]
  val actionBuilder: DefaultActionBuilder = app.injector.instanceOf[DefaultActionBuilder]
  val fakeAction: Action[AnyContent]      = actionBuilder(_ => Results.Ok)

  val utr = "0987654321"

  override lazy val trustsAuth = new TrustsAuthorisedFunctions(mockAuthConnector, appConfig)

  private val noEnrollment = Enrolments(Set())

  private def authRetrievals(
    affinityGroup: AffinityGroup,
    enrolment: Enrolments
  ): Future[Some[String] ~ Some[AffinityGroup] ~ Enrolments] =
    Future.successful(new ~(new ~(Some("id"), Some(affinityGroup)), enrolment))

  private val agentEnrolment = Enrolments(
    Set(Enrolment("HMRC-AS-AGENT", List(EnrolmentIdentifier("AgentReferenceNumber", "SomeVal")), "Activated", None))
  )

  private val emptyAgentEnrolment = Enrolments(
    Set(Enrolment("HMRC-AS-AGENT", List(EnrolmentIdentifier("AgentReferenceNumber", "")), "Activated", None))
  )

  private val trustsTaxableEnrolment = Enrolments(
    Set(Enrolment("HMRC-TERS-ORG", List(EnrolmentIdentifier("SAUTR", utr)), "Activated", None))
  )

  private val emptyTaxableEnrolment = Enrolments(
    Set(Enrolment("HMRC-TERS-ORG", List(EnrolmentIdentifier("SAUTR", "")), "Activated", None))
  )

  private val trustsNonTaxableEnrolment = Enrolments(
    Set(Enrolment("HMRC-TERSNT-ORG", List(EnrolmentIdentifier("URN", utr)), "Activated", None))
  )

  private val emptyNonTaxableEnrolment = Enrolments(
    Set(Enrolment("HMRC-TERSNT-ORG", List(EnrolmentIdentifier("URN", "")), "Activated", None))
  )

  private def mockAuthRetrievals(
                                  internalId: Option[String],
                                  affinityGroup: Option[AffinityGroup],
                                  enrolments: Enrolments
                                ): Unit = {

    val retrievals: RetrievalType =
      new~(new~(internalId, affinityGroup), enrolments)

    when(
      mockAuthConnector.authorise(
        any(),
        any[Retrieval[RetrievalType]]()
      )(using any(), any())
    ).thenReturn(Future.successful(retrievals))
  }

  private def identifierAction: AffinityGroupIdentifierAction[AnyContent] =
    new AffinityGroupIdentifierAction(
      fakeAction,
      trustsAuth,
      appConfig
    )

  "invoking an AuthenticatedIdentifier" when {
    "an Agent user" must {

      "redirect the user to the create agent services page" when {

        "hasn't enrolled an Agent Services Account" in {

          val application = applicationBuilder(userAnswers = None).build()

          when(mockAuthConnector.authorise(any(), any[Retrieval[RetrievalType]]())(using any(), any()))
            .thenReturn(authRetrievals(AffinityGroup.Agent, noEnrollment))

          val result = new AffinityGroupIdentifierAction(fakeAction, trustsAuth, appConfig).apply(fakeRequest)

          status(result)           mustBe SEE_OTHER
          redirectLocation(result) mustBe Some(appConfig.createAgentServicesAccountUrl)
          application.stop()
        }

        "has an empty agent enrolment" in {

          val application = applicationBuilder(userAnswers = None).build()

          when(mockAuthConnector.authorise(any(), any[Retrieval[RetrievalType]]())(using any(), any()))
            .thenReturn(authRetrievals(AffinityGroup.Agent, emptyAgentEnrolment))

          val result = new AffinityGroupIdentifierAction(fakeAction, trustsAuth, appConfig).apply(fakeRequest)

          status(result)           mustBe SEE_OTHER
          redirectLocation(result) mustBe Some(appConfig.createAgentServicesAccountUrl)
          application.stop()
        }
      }

      "has correctly enrolled an Agent Services Account" must {
        "allow user to continue" in {

          val application = applicationBuilder(userAnswers = None).build()

          when(mockAuthConnector.authorise(any(), any[Retrieval[RetrievalType]]())(using any(), any()))
            .thenReturn(authRetrievals(AffinityGroup.Agent, agentEnrolment))

          val result = new AffinityGroupIdentifierAction(fakeAction, trustsAuth, appConfig).apply(fakeRequest)

          status(result) mustBe OK
          application.stop()
        }
      }
    }

    "an Org user" when {

      "with no enrolments" must {
        "allow user to continue" in {

          val application = applicationBuilder(userAnswers = None).build()

          when(mockAuthConnector.authorise(any(), any[Retrieval[RetrievalType]]())(using any(), any()))
            .thenReturn(authRetrievals(AffinityGroup.Organisation, agentEnrolment))

          val result = new AffinityGroupIdentifierAction(fakeAction, trustsAuth, appConfig).apply(fakeRequest)

          status(result) mustBe OK
          application.stop()
        }
      }

      "with taxable trusts enrolments" when {

        "enrolment has an identifier" must {
          "redirect to maintain-a-trust" in {

            val application = applicationBuilder(userAnswers = None).build()

            when(mockAuthConnector.authorise(any(), any[Retrieval[RetrievalType]]())(using any(), any()))
              .thenReturn(authRetrievals(AffinityGroup.Organisation, trustsTaxableEnrolment))

            val result = new AffinityGroupIdentifierAction(fakeAction, trustsAuth, appConfig).apply(fakeRequest)

            status(result)                 mustBe SEE_OTHER
            redirectLocation(result).value mustBe s"${appConfig.maintainATrustFrontendUrl}"
            application.stop()
          }
          "enrolment has no identifier" must {
            "continue without enrolment" in {

              val application = applicationBuilder(userAnswers = None).build()

              when(mockAuthConnector.authorise(any(), any[Retrieval[RetrievalType]]())(using any(), any()))
                .thenReturn(authRetrievals(AffinityGroup.Organisation, emptyTaxableEnrolment))

              val result = new AffinityGroupIdentifierAction(fakeAction, trustsAuth, appConfig).apply(fakeRequest)

              status(result) mustBe OK
              application.stop()
            }
          }
        }
      }

      "with non-taxable trusts enrolments" when {

        "enrolment has an identifier" must {
          "redirect to maintain-a-trust" in {

            val application = applicationBuilder(userAnswers = None).build()

            when(mockAuthConnector.authorise(any(), any[Retrieval[RetrievalType]]())(using any(), any()))
              .thenReturn(authRetrievals(AffinityGroup.Organisation, trustsNonTaxableEnrolment))

            val result = new AffinityGroupIdentifierAction(fakeAction, trustsAuth, appConfig).apply(fakeRequest)

            status(result)                 mustBe SEE_OTHER
            redirectLocation(result).value mustBe s"${appConfig.maintainATrustFrontendUrl}"
            application.stop()
          }
        }
        "enrolment has no identifier" must {
          "continue without enrolment" in {

            val application = applicationBuilder(userAnswers = None).build()

            when(mockAuthConnector.authorise(any(), any[Retrieval[RetrievalType]]())(using any(), any()))
              .thenReturn(authRetrievals(AffinityGroup.Organisation, emptyNonTaxableEnrolment))

            val result = new AffinityGroupIdentifierAction(fakeAction, trustsAuth, appConfig).apply(fakeRequest)

            status(result) mustBe OK
            application.stop()
          }
        }
      }
    }

    "an Individual user" must {
      "redirect the user to the unauthorised page" in {

        val application = applicationBuilder(userAnswers = None).build()

        when(mockAuthConnector.authorise(any(), any[Retrieval[RetrievalType]]())(using any(), any()))
          .thenReturn(authRetrievals(AffinityGroup.Individual, noEnrollment))

        val result = new AffinityGroupIdentifierAction(fakeAction, trustsAuth, appConfig).apply(fakeRequest)

        status(result)           mustBe SEE_OTHER
        redirectLocation(result) mustBe Some(controllers.routes.UnauthorisedController.onPageLoad.url)

        application.stop()
      }
    }

    "the user hasn't logged in" must {
      "redirect the user to log in " in {

        val application = applicationBuilder(userAnswers = None).build()

        when(
          mockAuthConnector.authorise(any(), any[Retrieval[RetrievalType]]())(using any(), any())
        ).thenReturn(Future failed MissingBearerToken())

        val result = new AffinityGroupIdentifierAction(fakeAction, trustsAuth, appConfig).apply(fakeRequest)

        status(result) mustBe SEE_OTHER

        redirectLocation(result).get mustBe
          s"${frontendAppConfig.loginUrl}?continue=http%3A%2F%2Flocalhost%3A9781%2Ftrusts-registration&origin=register-trust-beneficiary-frontend"
        application.stop()
      }
    }

    "the user's session has expired" must {
      "redirect the user to log in " in {

        val application = applicationBuilder(userAnswers = None).build()

        when(
          mockAuthConnector.authorise(any(), any[Retrieval[RetrievalType]]())(using any(), any())
        ).thenReturn(Future failed BearerTokenExpired())

        val result = new AffinityGroupIdentifierAction(fakeAction, trustsAuth, appConfig).apply(fakeRequest)

        status(result) mustBe SEE_OTHER

        redirectLocation(result).get mustBe
          s"${frontendAppConfig.loginUrl}?continue=http%3A%2F%2Flocalhost%3A9781%2Ftrusts-registration&origin=register-trust-beneficiary-frontend"
        application.stop()
      }
    }

    "the user doesn't have sufficient enrolments" must {
      "redirect the user to the unauthorised page" in {

        val application = applicationBuilder(userAnswers = None).build()

        when(
          mockAuthConnector.authorise(any(), any[Retrieval[RetrievalType]]())(using any(), any())
        ).thenReturn(Future failed InsufficientEnrolments())

        val result = new AffinityGroupIdentifierAction(fakeAction, trustsAuth, appConfig).apply(fakeRequest)

        status(result) mustBe SEE_OTHER

        redirectLocation(result) mustBe Some(controllers.routes.UnauthorisedController.onPageLoad.url)
        application.stop()
      }
    }

    "the user doesn't have sufficient confidence level" must {
      "redirect the user to the unauthorised page" in {

        val application = applicationBuilder(userAnswers = None).build()

        when(
          mockAuthConnector.authorise(any(), any[Retrieval[RetrievalType]]())(using any(), any())
        ).thenReturn(Future failed InsufficientConfidenceLevel())

        val result = new AffinityGroupIdentifierAction(fakeAction, trustsAuth, appConfig).apply(fakeRequest)

        status(result) mustBe SEE_OTHER

        redirectLocation(result) mustBe Some(controllers.routes.UnauthorisedController.onPageLoad.url)
        application.stop()
      }
    }

    "the user used an unaccepted auth provider" must {
      "redirect the user to the unauthorised page" in {

        val application = applicationBuilder(userAnswers = None).build()

        when(
          mockAuthConnector.authorise(any(), any[Retrieval[RetrievalType]]())(using any(), any())
        ).thenReturn(Future failed UnsupportedAuthProvider())

        val result = new AffinityGroupIdentifierAction(fakeAction, trustsAuth, appConfig).apply(fakeRequest)

        status(result) mustBe SEE_OTHER

        redirectLocation(result) mustBe Some(controllers.routes.UnauthorisedController.onPageLoad.url)
        application.stop()
      }
    }

    "the user has an unsupported affinity group" must {
      "redirect the user to the unauthorised page" in {

        val application = applicationBuilder(userAnswers = None).build()

        when(
          mockAuthConnector.authorise(any(), any[Retrieval[RetrievalType]]())(using any(), any())
        ).thenReturn(Future failed UnsupportedAffinityGroup())

        val result = new AffinityGroupIdentifierAction(fakeAction, trustsAuth, appConfig).apply(fakeRequest)

        status(result) mustBe SEE_OTHER

        redirectLocation(result) mustBe Some(controllers.routes.UnauthorisedController.onPageLoad.url)
        application.stop()
      }
    }

    "the user has an unsupported credential role" must {
      "redirect the user to the unauthorised page" in {

        val application = applicationBuilder(userAnswers = None).build()

        when(
          mockAuthConnector.authorise(any(), any[Retrieval[RetrievalType]]())(using any(), any())
        ).thenReturn(Future failed UnsupportedCredentialRole())

        val result = new AffinityGroupIdentifierAction(fakeAction, trustsAuth, appConfig).apply(fakeRequest)

        status(result) mustBe SEE_OTHER

        redirectLocation(result) mustBe Some(controllers.routes.UnauthorisedController.onPageLoad.url)
        application.stop()
      }
    }

    "AffinityGroupIdentifierAction scenarios" must {

      "redirect an agent to create an Agent Services Account when the ARN identifier is missing" in {

        val enrolments = Enrolments(
          Set(
            Enrolment(
              "HMRC-AS-AGENT",
              List.empty[EnrolmentIdentifier],
              "Activated",
              None
            )
          )
        )

        mockAuthRetrievals(
          Some("id"),
          Some(AffinityGroup.Agent),
          enrolments
        )

        val result = identifierAction.apply(fakeRequest)

        status(result) mustBe SEE_OTHER

        redirectLocation(result).value mustBe
          appConfig.createAgentServicesAccountUrl
      }

      "allow an organisation with no enrolments to continue" in {

        mockAuthRetrievals(
          Some("id"),
          Some(AffinityGroup.Organisation),
          noEnrollment
        )

        val result = identifierAction.apply(fakeRequest)

        status(result) mustBe OK
      }

      "allow an organisation to continue when the taxable enrolment identifier is missing" in {

        val enrolments = Enrolments(
          Set(
            Enrolment(
              "HMRC-TERS-ORG",
              List.empty[EnrolmentIdentifier],
              "Activated",
              None
            )
          )
        )

        mockAuthRetrievals(
          Some("id"),
          Some(AffinityGroup.Organisation),
          enrolments
        )

        val result = identifierAction.apply(fakeRequest)

        status(result) mustBe OK
      }

      "allow an organisation to continue when the non-taxable enrolment identifier is missing" in {

        val enrolments = Enrolments(
          Set(
            Enrolment(
              "HMRC-TERSNT-ORG",
              List.empty[EnrolmentIdentifier],
              "Activated",
              None
            )
          )
        )

        mockAuthRetrievals(
          Some("id"),
          Some(AffinityGroup.Organisation),
          enrolments
        )

        val result = identifierAction.apply(fakeRequest)

        status(result) mustBe OK
      }

      "redirect to the unauthorised page when the affinity group is missing" in {

        mockAuthRetrievals(
          Some("id"),
          None,
          noEnrollment
        )

        val result = identifierAction.apply(fakeRequest)

        status(result) mustBe SEE_OTHER

        redirectLocation(result).value mustBe
          controllers.routes.UnauthorisedController.onPageLoad.url
      }

      "throw an UnauthorizedException when the internal ID is missing" in {

        mockAuthRetrievals(
          None,
          Some(AffinityGroup.Organisation),
          noEnrollment
        )

        val result = identifierAction.apply(fakeRequest)

        val exception = result.failed.futureValue

        exception mustBe a[UnauthorizedException]

        exception.getMessage mustBe
          "Unable to retrieve internal Id"
      }

      "propagate an unexpected authentication exception" in {

        val exception =
          new RuntimeException("Unexpected authentication error")

        when(
          mockAuthConnector.authorise(
            any(),
            any[Retrieval[RetrievalType]]()
          )(using any(), any())
        ).thenReturn(Future.failed(exception))

        val result = identifierAction.apply(fakeRequest)

        result.failed.futureValue mustBe exception
      }

      "construct the correct IdentifierRequest for an authenticated agent" in {

        val originalRequest = fakeRequest

        val capturingAction: Action[AnyContent] =
          actionBuilder { request =>

            request match {

              case identifierRequest: IdentifierRequest[?] =>

                identifierRequest.identifier mustBe "id"

                identifierRequest.affinityGroup mustBe
                  AffinityGroup.Agent

                identifierRequest.enrolments mustBe
                  agentEnrolment

                identifierRequest.agentARN mustBe
                  Some("SomeVal")

                identifierRequest.request mustBe
                  originalRequest

                Results.Ok

              case _ =>
                fail("Expected an IdentifierRequest")
            }
          }

        mockAuthRetrievals(
          Some("id"),
          Some(AffinityGroup.Agent),
          agentEnrolment
        )

        val action = new AffinityGroupIdentifierAction(
          capturingAction,
          trustsAuth,
          appConfig
        )

        val result = action.apply(originalRequest)

        status(result) mustBe OK
      }

      "construct the correct IdentifierRequest for an authenticated organisation" in {

        val originalRequest = fakeRequest

        val capturingAction: Action[AnyContent] =
          actionBuilder { request =>

            request match {

              case identifierRequest: IdentifierRequest[?] =>

                identifierRequest.identifier mustBe "id"

                identifierRequest.affinityGroup mustBe
                  AffinityGroup.Organisation

                identifierRequest.enrolments mustBe
                  noEnrollment

                identifierRequest.agentARN mustBe None

                identifierRequest.request mustBe
                  originalRequest

                Results.Ok

              case _ =>
                fail("Expected an IdentifierRequest")
            }
          }

        mockAuthRetrievals(
          Some("id"),
          Some(AffinityGroup.Organisation),
          noEnrollment
        )

        val action = new AffinityGroupIdentifierAction(
          capturingAction,
          trustsAuth,
          appConfig
        )

        val result = action.apply(originalRequest)

        status(result) mustBe OK
      }

      "delegate the body parser to the underlying action" in {

        identifierAction.parser mustBe fakeAction.parser
      }

      "delegate the execution context to the underlying action" in {

        identifierAction.executionContext mustBe
          fakeAction.executionContext
      }
    }
  }

}
