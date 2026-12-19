<%--
/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */
--%>

<%@ include file="/init.jsp" %>

<%
InvitedAccountUserDisplayContext invitedAccountUserDisplayContext = (InvitedAccountUserDisplayContext)request.getAttribute(WebKeys.PORTLET_DISPLAY_CONTEXT);

portletDisplay.setShowBackIcon(false);
%>

<c:choose>
	<c:when test='<%= SessionMessages.contains(renderRequest, "invitationAccepted") %>'>
		<clay:sheet>
			<h2 class="sheet-title">
				<liferay-ui:message key="accept-invitation-to-collaborate" />
			</h2>

			<clay:sheet-section>
				<clay:alert
					displayType="success"
					message="your-request-completed-successfully"
				/>
			</clay:sheet-section>

			<clay:sheet-footer>
				<clay:link
					cssClass="btn btn-primary"
					displayType="null"
					href="<%= themeDisplay.getURLHome() %>"
					label='<%= LanguageUtil.get(request, "continue") %>'
					role="button"
				/>
			</clay:sheet-footer>
		</clay:sheet>
	</c:when>
	<c:when test="<%= invitedAccountUserDisplayContext == null %>">
		<liferay-util:include page="/account_user_registration/error.jsp" servletContext="<%= application %>" />
	</c:when>
	<c:otherwise>
		<portlet:actionURL name="/account_admin/create_account_user" var="acceptInvitationURL" />

		<liferay-frontend:edit-form
			action="<%= acceptInvitationURL %>"
			cssClass="pt-0"
		>
			<liferay-frontend:edit-form-body>
				<aui:input name="ticketKey" type="hidden" value="<%= invitedAccountUserDisplayContext.getTicketKey() %>" />

				<h2 class="sheet-title">
					<liferay-ui:message key="<%= invitedAccountUserDisplayContext.getTitle() %>" />
				</h2>

				<clay:sheet-section>
					<div class="form-group">
						<label>
							<liferay-ui:message key="email-address" />
						</label>

						<div class="form-control-plaintext">
							<%= HtmlUtil.escape(invitedAccountUserDisplayContext.getEmailAddress()) %>
						</div>
					</div>

					<c:if test="<%= !themeDisplay.isSignedIn() %>">
						<clay:alert
							message="please-sign-in-to-continue"
						/>
					</c:if>
				</clay:sheet-section>
			</liferay-frontend:edit-form-body>

			<liferay-frontend:edit-form-footer>
				<c:choose>
					<c:when test="<%= themeDisplay.isSignedIn() %>">
						<liferay-frontend:edit-form-buttons
							redirect="<%= themeDisplay.getURLHome() %>"
							submitLabel="accept"
						/>
					</c:when>
					<c:otherwise>
						<clay:link
							cssClass="btn btn-primary"
							displayType="null"
							href='<%= HttpComponentsUtil.addParameter(themeDisplay.getURLSignIn(), "redirect", themeDisplay.getURLCurrent()) %>'
							label='<%= LanguageUtil.get(request, "sign-in") %>'
							role="button"
						/>

						<clay:link
							cssClass="btn btn-secondary"
							displayType="null"
							href="<%= themeDisplay.getURLHome() %>"
							label='<%= LanguageUtil.get(request, "cancel") %>'
							role="button"
						/>
					</c:otherwise>
				</c:choose>
			</liferay-frontend:edit-form-footer>
		</liferay-frontend:edit-form>
	</c:otherwise>
</c:choose>