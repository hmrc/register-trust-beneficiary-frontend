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

package forms.mappings

import models.Enumerable
import play.api.data.FieldMapping
import play.api.data.Forms.of

import java.time.LocalDate

trait Mappings extends Formatters with Constraints {

  protected def nino(errorKey: String = "error.required"): FieldMapping[String] =
    of(using ninoFormatter(errorKey))

  protected def text(errorKey: String = "error.required"): FieldMapping[String] =
    of(using stringFormatter(errorKey))

  protected def postcode(
    requiredKey: String = "error.required",
    invalidKey: String = "error.postcodeInvalid"
  ): FieldMapping[String] =
    of(using postcodeFormatter(requiredKey, invalidKey))

  protected def boolean(
    requiredKey: String = "error.required",
    invalidKey: String = "error.boolean"
  ): FieldMapping[Boolean] =
    of(using booleanFormatter(requiredKey, invalidKey))

  protected def enumerable[A](requiredKey: String = "error.required", invalidKey: String = "error.invalid")(using
    ev: Enumerable[A]
  ): FieldMapping[A] =
    of(using enumerableFormatter[A](requiredKey, invalidKey))

  protected def currency(
    requiredKey: String = "error.required",
    invalidKey: String = "error.invalid"
  ): FieldMapping[String] =
    of(using currencyFormatter(requiredKey, invalidKey))

  protected def localDate(
    invalidKey: String,
    allRequiredKey: String,
    twoRequiredKey: String,
    requiredKey: String
  ): FieldMapping[LocalDate] =
    of(using new LocalDateFormatter(invalidKey, allRequiredKey, twoRequiredKey, requiredKey))

  protected def incomePercentage(prefix: String): FieldMapping[Int] =
    of(using
      percentageFormatter(
        s"$prefix.error.required",
        s"$prefix.error.integer",
        s"$prefix.error.non_numeric",
        s"$prefix.error.less_than_100"
      )
    )

}
