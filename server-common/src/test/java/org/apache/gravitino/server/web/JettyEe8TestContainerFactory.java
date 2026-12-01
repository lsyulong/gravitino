/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 *  http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */
package org.apache.gravitino.server.web;

import java.net.URI;
import javax.ws.rs.core.UriBuilder;
import org.eclipse.jetty.ee8.servlet.ServletContextHandler;
import org.eclipse.jetty.ee8.servlet.ServletHolder;
import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.server.ServerConnector;
import org.glassfish.jersey.client.ClientConfig;
import org.glassfish.jersey.servlet.ServletContainer;
import org.glassfish.jersey.test.DeploymentContext;
import org.glassfish.jersey.test.spi.TestContainer;
import org.glassfish.jersey.test.spi.TestContainerException;
import org.glassfish.jersey.test.spi.TestContainerFactory;

/** Runs Jersey REST tests on the same Jetty EE8 servlet runtime as the server. */
public final class JettyEe8TestContainerFactory implements TestContainerFactory {
  /** Creates an isolated servlet deployment for a Jersey test. */
  @Override
  public TestContainer create(URI baseUri, DeploymentContext deployment) {
    return new Container(baseUri, deployment);
  }

  private static final class Container implements TestContainer {
    private final Server server = new Server();
    private final ServerConnector connector = new ServerConnector(server);
    private URI baseUri;

    private Container(URI uri, DeploymentContext deployment) {
      baseUri = UriBuilder.fromUri(uri).path(deployment.getContextPath()).build();
      connector.setHost(uri.getHost());
      connector.setPort(uri.getPort());
      server.addConnector(connector);
      ServletContextHandler context = new ServletContextHandler();
      context.setContextPath(baseUri.getPath());
      context.addServlet(
          new ServletHolder(new ServletContainer(deployment.getResourceConfig())), "/*");
      server.setHandler(context.getCoreContextHandler());
    }

    @Override
    public ClientConfig getClientConfig() {
      return new ClientConfig();
    }

    @Override
    public URI getBaseUri() {
      return baseUri;
    }

    @Override
    public void start() {
      try {
        server.start();
        baseUri = UriBuilder.fromUri(baseUri).port(connector.getLocalPort()).build();
      } catch (Exception e) {
        throw new TestContainerException(e);
      }
    }

    @Override
    public void stop() {
      try {
        server.stop();
      } catch (Exception e) {
        throw new TestContainerException(e);
      }
    }
  }
}
