/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.blogs.internal.util;

import com.liferay.petra.function.UnsafeFunction;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.kernel.util.InetAddressUtil;

import java.net.InetAddress;
import java.net.URL;
import java.net.UnknownHostException;

/**
 * @author Akhash Ramprakash
 */
public class LinkbackURLUtil {

	public static boolean isAllowedURL(String urlString) {
		return isAllowedURL(
			urlString, LinkbackURLUtil::_getInetAddressesByName);
	}

	public static boolean isAllowedURL(
		String urlString,
		UnsafeFunction<String, InetAddress[], UnknownHostException>
			unsafeFunction) {

		try {
			if (!urlString.startsWith(Http.HTTP_WITH_SLASH) &&
				!urlString.startsWith(Http.HTTPS_WITH_SLASH)) {

				return false;
			}

			URL url = new URL(urlString);

			InetAddress[] inetAddresses = unsafeFunction.apply(url.getHost());

			if (ArrayUtil.isEmpty(inetAddresses)) {
				return false;
			}

			for (InetAddress inetAddress : inetAddresses) {
				if (InetAddressUtil.isLocalInetAddress(inetAddress)) {
					return false;
				}
			}

			return true;
		}
		catch (Exception exception) {
			if (_log.isDebugEnabled()) {
				_log.debug(exception);
			}
		}

		return false;
	}

	private static InetAddress[] _getInetAddressesByName(String domain)
		throws UnknownHostException {

		if (InetAddressUtil.getInetAddressByName(domain) == null) {
			return null;
		}

		return InetAddress.getAllByName(domain);
	}

	private static final Log _log = LogFactoryUtil.getLog(
		LinkbackURLUtil.class);

}