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

package controllers.register

import base.SpecBase
import config.FrontendAppConfig
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.{eq as eqTo, *}
import org.mockito.Mockito.{never, times, verify}
import play.api.inject.bind
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import uk.gov.hmrc.play.audit.http.connector.AuditConnector

import java.net.URLDecoder

class LogoutControllerSpec extends SpecBase {

  private val expectedRedirectUrl =
    "http://localhost:9553/gg/sign-out?continue=http://localhost:9514/feedback/trusts?useServiceNavigation"

  private val logoutAuditConfigKey =
    "microservice.services.features.auditing.logout"

  "LogoutController" must {

    "redirect to feedback without sending an audit event when auditing is disabled" in {

      val mockAuditConnector = mock[AuditConnector]

      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers))
        .configure(logoutAuditConfigKey -> false)
        .overrides(bind[AuditConnector].toInstance(mockAuditConnector))
        .build()

      running(application) {

        application.injector
          .instanceOf[FrontendAppConfig]
          .logoutAudit mustBe false

        val request =
          FakeRequest(GET, routes.LogoutController.logout().url)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER

        URLDecoder.decode(
          redirectLocation(result).value,
          "UTF-8"
        ) mustBe expectedRedirectUrl

        verify(mockAuditConnector, never())
          .sendExplicitAudit(
            eqTo("trusts"),
            any[Map[String, String]]
          )(using any(), any())
      }
    }

    "redirect to feedback and send an audit event when auditing is enabled" in {

      val mockAuditConnector = mock[AuditConnector]

      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers))
        .configure(logoutAuditConfigKey -> true)
        .overrides(bind[AuditConnector].toInstance(mockAuditConnector))
        .build()

      running(application) {

        application.injector
          .instanceOf[FrontendAppConfig]
          .logoutAudit mustBe true

        val request =
          FakeRequest(GET, routes.LogoutController.logout().url)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER

        URLDecoder.decode(
          redirectLocation(result).value,
          "UTF-8"
        ) mustBe expectedRedirectUrl

        val auditDataCaptor =
          ArgumentCaptor.forClass(classOf[Map[String, String]])

        verify(mockAuditConnector, times(1))
          .sendExplicitAudit(
            eqTo("trusts"),
            auditDataCaptor.capture()
          )(using any(), any())

        val auditData = auditDataCaptor.getValue

        auditData("event")   mustBe "signout"
        auditData("service") mustBe "register-beneficiaries-frontend"
        auditData              must contain key "sessionId"
        auditData              must contain key "userGroup"
      }
    }
  }

}
