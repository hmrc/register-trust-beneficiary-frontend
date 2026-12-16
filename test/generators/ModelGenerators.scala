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

package generators

import models.core.pages.{FullName, InternationalAddress, UKAddress}
import models.registration.pages.{AddABeneficiary, CharityOrTrust, PassportOrIdCardDetails, WhatTypeOfBeneficiary}
import models.{CompanyOrEmploymentRelatedToAdd, YesNoDontKnow}
import org.scalacheck.Arbitrary.arbitrary
import org.scalacheck.{Arbitrary, Gen}

import java.time.LocalDate

trait ModelGenerators {

  given arbitraryLocalDate: Arbitrary[LocalDate] =
    Arbitrary {
      Gen.const(LocalDate.of(2010, 10, 10))
    }

  given arbitraryWhatTypeOfBeneficiary: Arbitrary[WhatTypeOfBeneficiary] =
    Arbitrary {
      Gen.oneOf(WhatTypeOfBeneficiary.values)
    }

  given arbitraryAddABeneficiary: Arbitrary[AddABeneficiary] =
    Arbitrary {
      Gen.oneOf(AddABeneficiary.values)
    }

  given arbitraryCharityOrTrust: Arbitrary[CharityOrTrust] =
    Arbitrary {
      Gen.oneOf(CharityOrTrust.values)
    }

  given arbitraryCompanyOrEmploymentRelated: Arbitrary[CompanyOrEmploymentRelatedToAdd] =
    Arbitrary {
      Gen.oneOf(CompanyOrEmploymentRelatedToAdd.values)
    }

  given arbitraryYesNoDontKnow: Arbitrary[YesNoDontKnow] =
    Arbitrary {
      Gen.oneOf(YesNoDontKnow.values)
    }

  given arbitraryUkAddress: Arbitrary[UKAddress] =
    Arbitrary {
      for {
        line1    <- arbitrary[String]
        line2    <- arbitrary[String]
        line3    <- arbitrary[String]
        line4    <- arbitrary[String]
        postcode <- arbitrary[String]
      } yield UKAddress(line1, line2, Some(line3), Some(line4), postcode)
    }

  given arbitraryInternationalAddress: Arbitrary[InternationalAddress] =
    Arbitrary {
      for {
        str <- arbitrary[String]
      } yield InternationalAddress(str, str, Some(str), str)
    }

  given arbitraryPassportOrIdCardDetails: Arbitrary[PassportOrIdCardDetails] =
    Arbitrary {
      for {
        country    <- arbitrary[String]
        cardNumber <- arbitrary[String]
        expiryDate <- arbitrary[LocalDate]
      } yield PassportOrIdCardDetails(country, cardNumber, expiryDate)
    }

  given arbitraryFullName: Arbitrary[FullName] =
    Arbitrary {
      for {
        str <- arbitrary[String]
      } yield FullName(str, Some(str), str)
    }

}
